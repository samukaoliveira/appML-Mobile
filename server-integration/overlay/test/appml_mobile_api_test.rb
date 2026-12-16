require_relative "../config/environment"
require "rails/test_help"
require "stringio"

class AppmlMobileApiTest < ActionDispatch::IntegrationTest
  setup do
    ActiveJob::Base.queue_adapter = :test
    ENV["APPML_MOBILE_JWT_SECRET"] = "test-only-" + "a" * 40
    ENV["APPML_PIX_KEY"] = "test@example.com"
    ENV["APPML_PIX_NAME"] = "TESTE"
    ENV["APPML_PIX_CITY"] = "RIO"
    @admin = ::Usuario.create!(nome: "Admin", email: "admin@example.test", password: "testing-password", role: "admin", ativo: true)
    @member = ::Usuario.create!(nome: "Membro", email: "member@example.test", password: "testing-password", role: "usuario", ativo: true)
    @ministry = ::Ministerio.create!(nome: "Equipe", lider: @admin.id)
    @link = ::Membro.create!(ministerio: @ministry, usuario: @member)
  end

  def login(user)
    post "/api/login/", params: { usuario: { email: user.email, password: "testing-password" } }, as: :json
    assert_response :success
    { "Authorization" => "Bearer #{response.parsed_body.fetch('token')}" }
  end

  test "session is revocable and common users cannot mutate resources" do
    headers = login(@member)
    get "/api/me", headers: headers
    assert_response :success
    caps = response.parsed_body.fetch("capabilities")
    assert_includes caps, "musicas.create"
    refute_includes caps, "escalas.manage"
    post "/api/admin/escalas", headers: headers, params: { escala: { nome: "Teste" } }, as: :json
    assert_response :forbidden
    delete "/api/logout/", headers: headers
    assert_response :no_content
    get "/api/me", headers: headers
    assert_response :unauthorized
    get "/api/recentes", headers: headers
    assert_response :not_found
  end

  test "scales, repertoire, optimistic locking and private events" do
    admin = login(@admin)
    member = login(@member)
    skill = ::TipoSkill.create!(nome: "Bateria")
    @member.tipo_skills << skill
    music = ::Musica.create!(nome: "Canção", interprete: "Grupo")
    version = ::Versao.create!(nome: "Versão", musica: music)
    get "/api/notificacoes", headers: member
    cursor = response.parsed_body.fetch("next_cursor")
    body = { escala: { nome: "Ensaio", data: Date.current.iso8601, ministerio_id: @ministry.id,
      baterista_id: @member.id, escalas_musicas: [{ musica_id: music.id, versao_id: version.id, tom: "C", posicao: 1 }] } }
    post "/api/admin/escalas", headers: admin, params: body, as: :json
    assert_response :created
    scale = response.parsed_body
    assert_equal "C", scale.fetch("escalas_musicas").first.fetch("tom")
    get "/api/minhas_escalas", headers: member
    assert_response :success
    assert_equal [scale.fetch("id")], response.parsed_body.map { |e| e.fetch("id") }
    get "/api/notificacoes", headers: member, params: { cursor: cursor }
    assert_equal ["criada"], response.parsed_body.fetch("items").map { |e| e.fetch("tipo") }
    patch "/api/admin/escalas/#{scale.fetch('id')}", headers: admin,
      params: { escala: { nome: "Culto", lock_version: scale.fetch("lock_version") } }, as: :json
    assert_response :success
    patch "/api/admin/escalas/#{scale.fetch('id')}", headers: admin,
      params: { escala: { nome: "Antiga", lock_version: scale.fetch("lock_version") } }, as: :json
    assert_response :conflict
    get "/api/admin/escalas/#{scale.fetch('id')}", headers: admin
    current = response.parsed_body.fetch("lock_version")
    patch "/api/admin/escalas/#{scale.fetch('id')}", headers: admin,
      params: { escala: { lock_version: current, escalas_musicas: [{ musica_id: music.id, versao_id: version.id, tom: "D", posicao: 1 }] } }, as: :json
    assert_response :success
    assert_operator response.parsed_body.fetch("lock_version"), :>, current
    other = ::Ministerio.create!(nome: "Outra", lider: @admin.id)
    hidden = ::Escala.create!(nome: "Oculta", data: Date.current, ministerio: other)
    get "/api/escalas/#{hidden.id}", headers: member
    assert_response :not_found
  end

  test "monthly generation and payment are idempotent and audited" do
    admin = login(@admin)
    member = login(@member)
    2.times do
      post "/api/ministerios/#{@ministry.id}/mensalidades", headers: admin,
        params: { mensalidades: { mes: 3, ano: 2027, valor: "25.50" } }, as: :json
      assert_response :created
    end
    assert_equal 1, ::Mensalidade.where(membro_id: @link.id).count
    get "/api/me", headers: member
    assert_response :success
    assert_equal @member.id, response.parsed_body.fetch("id")
    assert_equal [@link.id], ::Membro.where(usuario_id: @member.id).pluck(:id)
    assert_equal 1, ::Mensalidade.where(membro_id: ::Membro.where(usuario_id: @member.id).select(:id)).count
    get "/api/mensalidades", headers: member
    assert_response :success
    assert_equal 1, response.parsed_body.size, response.body
    charge = response.parsed_body.first
    assert_equal 3, charge.fetch("mes")
    assert_includes charge.fetch("pix_payload"), "540525.50"
    assert_includes charge.fetch("pix_payload"), "ML#{charge.fetch('id')}"
    path = "/api/mensalidades/#{charge.fetch('id')}/pagamento"
    patch path, headers: admin, as: :json
    assert_response :success
    patch path, headers: admin, as: :json
    assert_response :conflict
    assert_equal 1, AppmlMobile::PaymentAudit.where(mensalidade_id: charge.fetch("id")).count
    get "/api/mensalidades", headers: member
    assert_nil response.parsed_body.first.fetch("pix_payload")
  end

  test "audio links are signed and support byte ranges" do
    headers = login(@member)
    music = ::Musica.create!(nome: "Canção", interprete: "Grupo")
    version = ::Versao.create!(nome: "Áudio", musica: music)
    version.arquivo_audio.attach(io: StringIO.new("ID3test-audio"), filename: "test.mp3", content_type: "audio/mpeg", identify: false)
    get "/api/musicas/#{music.id}", headers: headers
    url = response.parsed_body.fetch("versoes").first.fetch("audio_url")
    get url, headers: { "Range" => "bytes=0-2" }
    assert_response :partial_content
    assert_equal "ID3", response.body
    get "#{url}x"
    assert_response :not_found
  end

  test "profile requires current password and recovery does not disclose accounts" do
    headers = login(@member)
    patch "/api/me", headers: headers, params: { usuario: { nome: "Alterado", senha_atual: "wrong" } }, as: :json
    assert_response :unprocessable_entity
    assert_equal "Membro", @member.reload.nome
    post "/api/password/recuperar", params: { email: "missing@example.test" }, as: :json
    assert_response :accepted
    post "/api/password/recuperar", params: { email: @member.email }, as: :json
    assert_response :accepted
  end
end
