module AppmlMobile
  module Serialization
    ROLE_FIELDS = {
      baterista_id: :baterista, baixista_id: :baixista, tecladista_id: :tecladista,
      guitarrista_id: :guitarrista, violonista_id: :violonista, saxofonista_id: :saxofonista,
      vocalista_id: :vocalista, vocalista_2_id: :vocalista_2, vocalista_3_id: :vocalista_3,
      vocalista_4_id: :vocalista_4
    }.freeze
    def user_json(u)
      { id: u.id, nome: u.nome, email: u.email, role: u.role, ativo: u.ativo,
        tipo_skill_ids: u.tipo_skill_ids }
    end

    def version_json(v)
      path = if v.arquivo_audio.attached?
        token = ApiController.audio_verifier.generate({ "version_id" => v.id, "blob_id" => v.arquivo_audio.blob.id }, expires_in: 15.minutes, purpose: :audio)
        "/api/media/#{token}"
      end
      { id: v.id, nome: v.nome, link_youtube: v.link_youtube, audio_url: path, musica_id: v.musica_id }
    end

    def music_json(m, detail: false)
      h = m.as_json(only: %i[id nome interprete tom_original ultimo_tom_tocado bmp_original ultimo_bpm_tocado obs])
      h[:versoes] = m.versao.order(:id).map { |v| version_json(v) } if detail
      h
    end

    def scale_json(e, detail: false, editable: false)
      ids = ROLE_FIELDS.values.map { |field| e.public_send(field).to_s }.select { |s| s.match?(/\A\d+\z/) }
      names = ::Usuario.where(id: ids).pluck(:id, :nome).to_h
      id_for = ->(field) { e.public_send(field).presence&.to_i }
      h = { id: e.id, nome: e.nome, data: e.data&.iso8601, hora: e.hora&.strftime("%H:%M"),
            ministerio_id: e.ministerio_id, ministerio_nome: ::Ministerio.find_by(id: e.ministerio_id)&.nome,
            funcao: e.funcao_do_membro(@usuario.id), lock_version: e.lock_version, obs: e.obs, outros: e.outros }
      if detail
        ROLE_FIELDS.each do |key, field|
          id = id_for.call(field)
          h[key] = id if editable
          h[field] = names[id] || (id ? nil : e.public_send(field).presence)
        end
        h[:vocalistas] = %i[vocalista vocalista_2 vocalista_3 vocalista_4].filter_map { |f| h[f] }
        h[:escalas_musicas] = ::EscalasMusica.where(escala_id: e.id).order(Arel.sql("posicao NULLS LAST"), :musica_id).filter_map do |em|
          next unless em.musica
          { id: em.musica.id, musica_id: em.musica.id, nome: em.musica.nome, tom: em.tom,
            posicao: em.posicao, versao_id: em.versao_id, versao: em.versao && version_json(em.versao) }
        end
      end
      h
    end

    def ministry_json(m)
      { id: m.id, nome: m.nome, lider_id: m.lider, administrador_id: m.administrador,
        lider: m.lider, administrador: m.administrador }
    end

    def charge_json(m)
      month = ::Mensalidade.meses[m.mes] || m.read_attribute_before_type_cast(:mes).to_i
      { id: m.id, membro_id: m.membro_id, mes: month, ano: m.ano, valor: m.valor&.to_s("F"),
        status: m.status, ministerio_nome: m.membro&.ministerio&.nome,
        pix_payload: m.status == "pendente" ? Pix.generate(m) : nil }
    end

    def resource_json(r, record, detail: false)
      case r
      when "escalas" then scale_json(record, detail: true, editable: true)
      when "musicas" then music_json(record, detail: detail)
      when "versoes" then version_json(record)
      when "ministerios" then ministry_json(record)
      when "usuarios" then user_json(record)
      when "membros" then { id: record.id, usuario_id: record.usuario_id, ministerio_id: record.ministerio_id, nome: record.usuario.nome }
      when "tipo_skills" then { id: record.id, nome: record.nome }
      end
    end
  end
end
