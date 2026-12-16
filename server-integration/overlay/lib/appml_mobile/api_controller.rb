module AppmlMobile
  class ApiController < ActionController::API
    include Policies
    include Serialization
    before_action :no_cache
    before_action :authenticate!, except: %i[login recover media missing]

    rescue_from Forbidden, with: :forbidden
    rescue_from Conflict, ActiveRecord::StaleObjectError, ActiveRecord::RecordNotUnique, with: :conflict
    rescue_from ActiveRecord::RecordNotFound, with: :not_found
    rescue_from InvalidInput, URI::InvalidURIError, ActionController::ParameterMissing, ActiveRecord::RecordInvalid,
                ActiveRecord::RecordNotDestroyed, JSON::ParserError, ArgumentError, with: :invalid

    def login
      data = params.require(:usuario).permit(:email, :password)
      user = ::Usuario.find_by(email: data[:email].to_s.strip.downcase)
      return unauthorized unless user&.ativo == true && user.valid_password?(data[:password].to_s)
      expires = 24.hours.from_now
      token = JWT.encode({ sub: user.id.to_s, jti: SecureRandom.uuid, iss: "appml-mobile",
                           exp: expires.to_i, iat: Time.current.to_i }, jwt_secret, "HS256")
      Session.create!(usuario_id: user.id, token_digest: Digest::SHA256.hexdigest(token), expires_at: expires)
      render json: { token: token, userId: user.id }
    end

    def logout
      @session.destroy!
      head :no_content
    end

    def me
      render json: user_json(@usuario).merge(capabilities: capabilities(@usuario))
    end

    def update_me
      data = params.require(:usuario).permit(:nome, :email, :senha_atual, :password, :password_confirmation)
      raise InvalidInput unless @usuario.valid_password?(data[:senha_atual].to_s)
      attrs = data.except(:senha_atual)
      attrs.delete(:password) if attrs[:password].blank?
      attrs.delete(:password_confirmation) if attrs[:password].blank?
      @usuario.update!(attrs)
      Session.where(usuario_id: @usuario.id).where.not(id: @session.id).delete_all if attrs[:password].present?
      render json: user_json(@usuario).merge(capabilities: capabilities(@usuario))
    end

    def recover
      email = params[:email].to_s.strip.downcase
      user = ::Usuario.find_by(email: email)
      user&.send_reset_password_instructions if user&.ativo == true
      head :accepted
    end

    def scales_index
      scope = scales
      if params[:personal]
        ids = Serialization::ROLE_FIELDS.values.map(&:to_s)
        clause = ids.map { |field| "CAST(#{field} AS text) = :id" }.join(" OR ")
        scope = scope.where(clause, id: @usuario.id.to_s).where("data >= ?", mobile_today.beginning_of_week(:monday))
      end
      scope = scope.where(ministerio_id: ministry!(params[:ministerio_id]).id) if params[:ministerio_id].present?
      scope = search(scope, %w[nome], date: true)
      scope = scope.order(data: params[:personal] ? :asc : :desc, id: params[:personal] ? :asc : :desc)
      # Typed Android lists use arrays and receive the next cursor in a header.
      records, cursor = page(scope)
      response.set_header("X-Next-Cursor", cursor.to_s) if cursor
      render json: records.map { |e| scale_json(e) }
    end

    def scale_show
      render json: scale_json(scale!(params[:id]), detail: true, editable: params[:editable].present?)
    end

    def music_index
      scope = search(::Musica.all, %w[nome interprete]).order(:nome, :id)
      records, cursor = page(scope)
      response.set_header("X-Next-Cursor", cursor.to_s) if cursor
      render json: records.map { |m| music_json(m) }
    end

    def music_show
      render json: music_json(::Musica.find(params[:id]), detail: true)
    end

    def candidates
      ministry = ministry!(params[:id])
      raise Forbidden unless capabilities(@usuario).any? { |c| %w[escalas.manage membros.manage].include?(c) }
      users = ::Usuario.where(ativo: true)
      members = ::Membro.where(ministerio_id: ministry.id)
      if params[:disponiveis] == "true"
        users = users.where.not(id: members.select(:usuario_id))
      else
        users = users.where(id: members.select(:usuario_id))
      end
      if params[:funcao].present?
        role = normalize(params[:funcao])
        allowed = { "bateria" => %w[bateria baterista], "baixo" => %w[baixo baixista],
                    "teclado" => %w[teclado tecladista], "guitarra" => %w[guitarra guitarrista],
                    "violao" => %w[violao violonista], "sax" => %w[sax saxofone saxofonista],
                    "voz" => %w[voz vocal vocalista] }.fetch(role) { raise InvalidInput }
        users = users.joins(:tipo_skills).where("LOWER(TRANSLATE(tipo_skills.nome, 'ãáàâéêíóôõúç', 'aaaaeeiooouc')) IN (?)", allowed).distinct
      end
      render json: users.order(:nome, :id).map { |u| { id: u.id, nome: u.nome } }
    end

    def index
      resource = params[:resource]
      authorize!(resource, "read") unless resource == "ministerios"
      scope = resource_scope(resource)
      scope = scope.where(ministerio_id: ministry!(params[:ministerio_id]).id) if resource == "escalas" && params[:ministerio_id].present?
      scope = search(scope, resource == "musicas" ? %w[nome interprete] : %w[nome]) if %w[musicas ministerios usuarios tipo_skills versoes].include?(resource)
      scope = scope.order(:id)
      records, cursor = page(scope)
      render json: { items: records.map { |r| resource_json(resource, r) }, next_cursor: cursor }
    end

    def show
      resource = params[:resource]
      authorize!(resource, "read") unless resource == "ministerios"
      record = resource_scope(resource).find(params[:id])
      render json: resource_json(resource, record, detail: true)
    end

    def create
      resource = params[:resource]
      authorize!(resource, "create")
      data = payload(resource)
      record = nil
      ActiveRecord::Base.transaction do
        record = build_record(resource, data)
        record.save!
        audit_user(record, "create") if resource == "usuarios"
        attach_audio(record) if resource == "versoes"
        replace_repertoire(record, data) if resource == "escalas"
      end
      render json: resource_json(resource, record, detail: true), status: :created
    end

    def update
      resource = params[:resource]
      authorize!(resource, "update")
      data = payload(resource)
      record = resource_scope(resource).find(params[:id])
      ActiveRecord::Base.transaction do
        record.lock!
        if resource == "escalas"
          raise Conflict unless data[:lock_version].present? && Integer(data[:lock_version]) == record.lock_version
        end
        assign_record(resource, record, data)
        record.updated_at_will_change! if resource == "escalas"
        record.save!
        Session.where(usuario_id: record.id).delete_all if resource == "usuarios" && data[:password].present?
        audit_user(record, "update") if resource == "usuarios"
        attach_audio(record) if resource == "versoes"
        replace_repertoire(record, data) if resource == "escalas" && data.key?(:escalas_musicas)
      end
      render json: resource_json(resource, record, detail: true)
    end

    def destroy
      resource = params[:resource]
      authorize!(resource, "delete")
      record = resource_scope(resource).find(params[:id])
      ActiveRecord::Base.transaction do
        record.lock!
        prevent_deletion!(resource, record)
        audit_user(record, "delete") if resource == "usuarios"
        record.destroy!
      end
      head :no_content
    end

    def my_charges
      members = ::Membro.where(usuario_id: @usuario.id).select(:id)
      charges = ::Mensalidade.where(membro_id: members).includes(membro: :ministerio).order(ano: :desc, mes: :desc, id: :desc)
      render json: charges.map { |m| charge_json(m) }
    end

    def admin_charges
      authorize!("mensalidades", "read")
      members = ::Membro.where(ministerio_id: ministries.select(:id))
      members = members.where(ministerio_id: ministry!(params[:ministerio_id]).id) if params[:ministerio_id].present?
      scope = ::Mensalidade.where(membro_id: members.select(:id))
      scope = scope.where(ano: Integer(params[:ano])) if params[:ano].present?
      scope = scope.where(mes: Integer(params[:mes])) if params[:mes].present?
      total = scope.where(status: "pago").sum(:valor)
      records, cursor = page(scope.includes(membro: :ministerio).order(:id))
      render json: { items: records.map { |m| charge_json(m) }, next_cursor: cursor, total_pago: total.to_s("F") }
    end

    def charge_show
      authorize!("mensalidades", "read")
      charge = ::Mensalidade.find(params[:id])
      ministry!(charge.membro.ministerio_id)
      render json: charge_json(charge)
    end

    def generate
      authorize!("mensalidades", "generate")
      ministry = ministry!(params[:id])
      data = params.require(:mensalidades).permit(:mes, :ano, :valor)
      count = Services.generate_charges(ministry, data[:mes], data[:ano], data[:valor])
      render json: { processados: count }, status: :created
    end

    def pay
      authorize!("mensalidades", "pay")
      charge = ::Mensalidade.find(params[:id])
      ministry!(charge.membro.ministerio_id)
      Services.pay(charge, @usuario)
      render json: charge_json(charge)
    end

    def events
      scope = Event.where(usuario_id: @usuario.id, escala_id: scales.select(:id))
      if params[:cursor].blank?
        return render json: { items: [], next_cursor: scope.maximum(:id).to_i.to_s }
      end
      cursor = Integer(params[:cursor])
      raise InvalidInput if cursor.negative?
      records = scope.where("id > ?", cursor).order(:id).limit(50).to_a
      # Recheck current ministry membership when delivering historical events.
      visible = scales.where(id: records.map(&:escala_id)).pluck(:id).to_set
      items = records.select { |e| visible.include?(e.escala_id) }.map do |e|
        { id: e.id, escala_id: e.escala_id, tipo: e.tipo, data: e.data&.iso8601 }
      end
      render json: { items: items, next_cursor: (records.last&.id || cursor).to_s }
    end

    def report
      authorize!("relatorios", "read")
      first = params[:inicio].present? ? Date.iso8601(params[:inicio]) : nil
      last = params[:fim].present? ? Date.iso8601(params[:fim]) : nil
      raise InvalidInput if first && last && first > last
      scope = scales
      last ||= mobile_today
      scope = scope.where("data >= ?", first) if first
      scope = scope.where("data <= ?", last) if last
      case params[:kind]
      when "mais_tocadas"
        counts = ::EscalasMusica.where(escala_id: scope.select(:id)).where.not(musica_id: nil).group(:musica_id).count
        names = ::Musica.where(id: counts.keys).pluck(:id, :nome).to_h
        items = counts.sort_by { |id, n| [-n, id] }.map { |id, n| { id: id, nome: names[id], count: n } }
      when "mais_escalas", "por_instrumento"
        counts = Hash.new(0)
        scope.find_each do |e|
          Serialization::ROLE_FIELDS.each do |key, field|
            id = e.public_send(field).to_s
            next unless id.match?(/\A\d+\z/)
            instrument = key.to_s.delete_suffix("_id").sub(/_\d+\z/, "")
            counts[[id.to_i, params[:kind] == "por_instrumento" ? instrument : nil]] += 1
          end
        end
        names = ::Usuario.where(id: counts.keys.map(&:first)).pluck(:id, :nome).to_h
        items = counts.sort_by { |(id, role), n| [-n, id, role.to_s] }.map do |(id, role), n|
          { id: id, nome: names[id], count: n, instrumento: role }
        end
      when "musicas_esquecidas"
        dates = ::EscalasMusica.where(escala_id: scope.select(:id)).joins(:escala).group(:musica_id).maximum("escalas.data")
        items = ::Musica.order(:nome, :id).filter_map do |m|
          date = dates[m.id]
          { id: m.id, nome: m.nome, ultima_data: date&.iso8601 } if date.nil? || date < mobile_today.prev_month(6)
        end
      else
        raise InvalidInput
      end
      render json: { items: items }
    end

    def app_update
      path = ENV["APPML_MOBILE_RELEASE_METADATA"]
      return head :not_found if path.blank?
      data = JSON.parse(File.read(path))
      url = URI.parse(data.fetch("apkUrl"))
      raise InvalidInput unless url.scheme == "https" && url.host.present? && url.userinfo.nil? &&
        data["sha256"].to_s.match?(/\A[0-9a-fA-F]{64}\z/) && Integer(data.fetch("versionCode")) > 0
      render json: data.slice("versionCode", "versionName", "apkUrl", "sha256")
    end

    def media
      data = audio_verifier.verified(params[:token], purpose: :audio)
      raise ActiveRecord::RecordNotFound unless data
      version = ::Versao.find(data.fetch("version_id"))
      raise ActiveRecord::RecordNotFound unless version.arquivo_audio.attached? && version.arquivo_audio.blob.id == data.fetch("blob_id")
      blob = version.arquivo_audio.blob
      size = blob.byte_size
      range = request.headers["Range"]
      response.set_header("Accept-Ranges", "bytes")
      if range.present?
        match = /\Abytes=(\d+)-(\d*)\z/.match(range)
        return head :range_not_satisfiable unless match
        start = match[1].to_i
        stop = match[2].present? ? [match[2].to_i, size - 1].min : size - 1
        return head :range_not_satisfiable unless start <= stop && start < size
        response.set_header("Content-Range", "bytes #{start}-#{stop}/#{size}")
        send_data blob.download_chunk(start..stop), type: blob.content_type, disposition: "inline", status: :partial_content
      else
        send_data blob.download, type: blob.content_type, disposition: "inline"
      end
    end

    def missing
      head :not_found
    end

    private

    def no_cache
      response.set_header("Cache-Control", "no-store")
    end

    def jwt_secret
      secret = ENV.fetch("APPML_MOBILE_JWT_SECRET")
      raise "APPML_MOBILE_JWT_SECRET must contain at least 32 bytes" if secret.bytesize < 32
      secret
    end

    def audio_verifier
      self.class.audio_verifier
    end

    def self.audio_verifier
      key = Rails.application.key_generator.generate_key("appml-mobile-audio", 32)
      ActiveSupport::MessageVerifier.new(key, digest: "SHA256", url_safe: true)
    end

    def authenticate!
      token = request.headers["Authorization"].to_s[/\ABearer ([^\s]+)\z/i, 1]
      return unauthorized unless token
      claims = JWT.decode(token, jwt_secret, true, algorithm: "HS256", iss: "appml-mobile", verify_iss: true).first
      return unauthorized unless claims["exp"].is_a?(Integer) && claims["jti"].present?
      @session = Session.find_by(token_digest: Digest::SHA256.hexdigest(token), usuario_id: claims["sub"])
      @usuario = @session&.usuario
      return unauthorized unless @session && @session.expires_at > Time.current && @usuario&.ativo == true
    rescue JWT::DecodeError
      unauthorized
    end

    def unauthorized
      render json: { error: "Sessão ou credenciais inválidas" }, status: :unauthorized
    end

    def forbidden
      render json: { error: "Acesso negado" }, status: :forbidden
    end

    def conflict
      render json: { error: "Registro alterado ou em uso" }, status: :conflict
    end

    def not_found
      render json: { error: "Registro não encontrado" }, status: :not_found
    end

    def invalid
      render json: { error: "Dados inválidos" }, status: :unprocessable_entity
    end

    def mobile_today
      zone = ActiveSupport::TimeZone[ENV.fetch("APPML_MOBILE_TIME_ZONE", "America/Sao_Paulo")]
      raise "Invalid APPML_MOBILE_TIME_ZONE" unless zone
      Time.current.in_time_zone(zone).to_date
    end

    def normalize(value)
      I18n.transliterate(value.to_s).downcase.strip
    end

    def search(scope, columns, date: false)
      q = params[:nome].to_s.strip
      return scope if q.empty?
      pattern = "%#{ActiveRecord::Base.sanitize_sql_like(q)}%"
      conditions = columns.map { |c| "#{c} ILIKE :q" }
      conditions << "TO_CHAR(data, 'DD/MM/YYYY') ILIKE :q OR TO_CHAR(data, 'YYYY-MM-DD') ILIKE :q" if date
      scope.where(conditions.join(" OR "), q: pattern)
    end

    def page(scope)
      offset = params[:cursor].present? ? Integer(params[:cursor]) : 0
      raise InvalidInput if offset.negative?
      records = scope.offset(offset).limit(51).to_a
      more = records.size > 50
      [records.first(50), more ? (offset + 50).to_s : nil]
    end

    def resource_scope(resource)
      case resource
      when "escalas" then scales
      when "musicas" then ::Musica.all
      when "versoes" then ::Versao.where(musica_id: ::Musica.find(params[:parent_id]).id)
      when "ministerios" then ministries
      when "membros" then ::Membro.where(ministerio_id: ministry!(params[:parent_id]).id)
      when "usuarios" then ::Usuario.all
      when "tipo_skills" then ::TipoSkill.all
      else raise InvalidInput
      end
    end

    def payload(resource)
      body = params[:dados].present? ? ActionController::Parameters.new(JSON.parse(params[:dados])) : params
      fields = {
        "escalas" => [:nome, :data, :hora, :ministerio_id, :obs, :outros, :lock_version,
          *Serialization::ROLE_FIELDS.keys, { escalas_musicas: %i[musica_id versao_id tom posicao] }],
        "musicas" => %i[nome interprete tom_original ultimo_tom_tocado bmp_original ultimo_bpm_tocado obs],
        "versoes" => %i[nome link_youtube], "ministerios" => %i[nome lider_id administrador_id],
        "membros" => [:usuario_id], "usuarios" => [:nome, :email, :role, :ativo, :password, { tipo_skill_ids: [] }],
        "tipo_skills" => [:nome]
      }.fetch(resource) { raise InvalidInput }
      wrapper = { "tipo_skills" => "tipo_skill", "versoes" => "versao" }.fetch(resource) { resource.singularize }
      body.require(wrapper).permit(*fields)
    end

    def build_record(resource, data)
      record = resource_scope_for_create(resource).new
      assign_record(resource, record, data)
      record
    end

    def resource_scope_for_create(resource)
      case resource
      when "escalas" then ::Escala
      when "musicas" then ::Musica
      when "versoes" then ::Versao
      when "ministerios" then ::Ministerio
      when "membros" then ::Membro
      when "usuarios" then ::Usuario
      when "tipo_skills" then ::TipoSkill
      else raise InvalidInput
      end
    end

    def assign_record(resource, record, data)
      attrs = data.to_h.symbolize_keys
      case resource
      when "escalas"
        ministry = ministry!(attrs.fetch(:ministerio_id, record.ministerio_id))
        attrs[:ministerio_id] = ministry.id
        Serialization::ROLE_FIELDS.each do |key, column|
          next unless attrs.key?(key)
          id = attrs.delete(key)
          if id.present?
            user = ::Usuario.find(id)
            raise InvalidInput unless user.ativo == true && ::Membro.exists?(usuario_id: user.id, ministerio_id: ministry.id)
            raise InvalidInput unless eligible?(user, column)
            attrs[column] = user.id
          else
            attrs[column] = nil
          end
        end
        voices = %i[vocalista vocalista_2 vocalista_3 vocalista_4].map { |key| attrs.fetch(key, record.public_send(key)) }.compact.map(&:to_s)
        raise InvalidInput if voices.uniq.size != voices.size
        attrs.delete(:escalas_musicas)
        attrs.delete(:lock_version)
      when "versoes"
        attrs[:musica_id] = ::Musica.find(params[:parent_id]).id
        if attrs[:link_youtube].present?
          url = URI.parse(attrs[:link_youtube])
          raise InvalidInput unless url.scheme == "https" && %w[youtube.com www.youtube.com m.youtube.com youtu.be].include?(url.host&.downcase) && url.userinfo.nil? && url.port == 443
        end
      when "ministerios"
        attrs[:lider] = attrs.delete(:lider_id) if attrs.key?(:lider_id)
        attrs[:administrador] = attrs.delete(:administrador_id) if attrs.key?(:administrador_id)
        %i[lider administrador].each { |key| ::Usuario.find(attrs[key]) if attrs[key].present? }
      when "membros"
        attrs[:ministerio_id] = ministry!(params[:parent_id]).id
        user = ::Usuario.find(attrs.fetch(:usuario_id) { raise InvalidInput })
        raise InvalidInput unless user.ativo == true
      when "usuarios"
        if record.persisted? && record.id == @usuario.id
          raise Forbidden if (attrs.key?(:role) && attrs[:role] != record.role) || (attrs.key?(:ativo) && !ActiveModel::Type::Boolean.new.cast(attrs[:ativo]))
        end
        raise InvalidInput if record.new_record? && attrs[:password].blank?
        attrs.delete(:password) if attrs[:password].blank?
        if attrs.key?(:tipo_skill_ids)
          ids = attrs[:tipo_skill_ids].reject(&:blank?)
          raise InvalidInput unless ::TipoSkill.where(id: ids).count == ids.uniq.size
        end
      end
      record.assign_attributes(attrs)
    end

    def eligible?(user, column)
      aliases = {
        baterista: %w[bateria baterista], baixista: %w[baixo baixista], tecladista: %w[teclado tecladista],
        guitarrista: %w[guitarra guitarrista], violonista: %w[violao violonista],
        saxofonista: %w[sax saxofone saxofonista], vocalista: %w[voz vocal vocalista],
        vocalista_2: %w[voz vocal vocalista], vocalista_3: %w[voz vocal vocalista], vocalista_4: %w[voz vocal vocalista]
      }
      user.tipo_skills.pluck(:nome).any? { |name| aliases.fetch(column).include?(normalize(name)) }
    end

    def replace_repertoire(scale, data)
      rows = data[:escalas_musicas] || []
      raise InvalidInput unless rows.is_a?(Array) && rows.size <= 4
      positions = []
      validated = rows.map do |row|
        pos = Integer(row[:posicao])
        raise InvalidInput unless (1..4).cover?(pos) && !positions.include?(pos)
        positions << pos
        music = ::Musica.find(row[:musica_id])
        version = row[:versao_id].present? ? ::Versao.find_by!(id: row[:versao_id], musica_id: music.id) : nil
        { escala_id: scale.id, musica_id: music.id, versao_id: version&.id, tom: row[:tom], posicao: pos }
      end
      ::EscalasMusica.where(escala_id: scale.id).delete_all
      validated.each { |attrs| ::EscalasMusica.create!(attrs) }
    end

    def attach_audio(version)
      file = params[:audio]
      return unless file
      raise InvalidInput unless file.respond_to?(:tempfile) && file.size <= 50.megabytes
      file.tempfile.rewind
      type = Marcel::MimeType.for(file.tempfile)
      raise InvalidInput unless %w[audio/mpeg audio/mp4 audio/ogg audio/wav audio/x-wav audio/flac audio/x-flac].include?(type)
      file.tempfile.rewind
      version.arquivo_audio.attach(io: file.tempfile, filename: file.original_filename, content_type: type, identify: false)
    end

    def audit_user(user, action)
      AccountAudit.create!(usuario_id: user.id, actor_id: @usuario.id, acao: action)
    end

    def prevent_deletion!(resource, record)
      blocked = case resource
      when "musicas" then ::EscalasMusica.exists?(musica_id: record.id) || ::Versao.exists?(musica_id: record.id)
      when "versoes" then ::EscalasMusica.exists?(versao_id: record.id)
      when "ministerios" then ::Membro.exists?(ministerio_id: record.id) || ::Escala.exists?(ministerio_id: record.id)
      when "membros" then ::Mensalidade.exists?(membro_id: record.id)
      when "usuarios"
        fields = Serialization::ROLE_FIELDS.values.map { |f| "CAST(#{f} AS text) = :id" }.join(" OR ")
        record.id == @usuario.id || ::Membro.exists?(usuario_id: record.id) ||
          ::Escala.where(fields, id: record.id.to_s).exists? || Event.exists?(usuario_id: record.id) || Session.exists?(usuario_id: record.id) ||
          ::Ministerio.where("lider = :id OR administrador = :id", id: record.id).exists?
      when "tipo_skills" then record.usuarios.exists?
      else false
      end
      raise Conflict if blocked
    end
  end
end
