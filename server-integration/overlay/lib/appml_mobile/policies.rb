module AppmlMobile
  module Policies
    RESOURCES = %w[escalas musicas versoes ministerios membros usuarios tipo_skills mensalidades relatorios].freeze
    def capabilities(user)
      return [] unless user&.ativo == true
      return RESOURCES.map { |r| "#{r}.manage" } + %w[mensalidades.generate mensalidades.pay relatorios.read] if user.admin?
      %w[musicas.read musicas.create versoes.read ministerios.read membros.read]
    end

    def authorize!(resource, action)
      caps = capabilities(@usuario)
      raise Forbidden unless caps.include?("#{resource}.#{action}") || caps.include?("#{resource}.manage")
    end

    def ministries
      @usuario.admin? ? ::Ministerio.all : ::Ministerio.where(id: ::Membro.where(usuario_id: @usuario.id).select(:ministerio_id))
    end

    def scales
      ::Escala.where(ministerio_id: ministries.select(:id))
    end

    def ministry!(id)
      ministries.find(id)
    end

    def scale!(id)
      scales.find(id)
    end
  end

  class Forbidden < StandardError; end
  class Conflict < StandardError; end
  class InvalidInput < StandardError; end
end
