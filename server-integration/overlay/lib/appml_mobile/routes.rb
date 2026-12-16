module AppmlMobile
  module Routes
    def self.draw(mapper)
      mapper.instance_exec do
        target = "appml_mobile/api"
        post "login", to: "#{target}#login"
        delete "logout", to: "#{target}#logout"
        get "me", to: "#{target}#me"
        patch "me", to: "#{target}#update_me"
        post "password/recuperar", to: "#{target}#recover"
        get "escalas", to: "#{target}#scales_index"
        get "minhas_escalas", to: "#{target}#scales_index", defaults: { personal: true }
        get "escalas/:id", to: "#{target}#scale_show"
        get "musicas", to: "#{target}#music_index"
        get "musicas/:id", to: "#{target}#music_show"
        get "mensalidades", to: "#{target}#my_charges"
        get "admin/mensalidades", to: "#{target}#admin_charges"
        get "admin/mensalidades/:id", to: "#{target}#charge_show"
        post "ministerios/:id/mensalidades", to: "#{target}#generate"
        patch "mensalidades/:id/pagamento", to: "#{target}#pay"
        get "ministerios/:id/candidatos", to: "#{target}#candidates"
        get "usuarios/candidatos", to: "#{target}#index", defaults: { resource: "usuarios" }

        { "admin/escalas" => "escalas", "musicas" => "musicas", "ministerios" => "ministerios",
          "usuarios" => "usuarios", "tipo_skills" => "tipo_skills",
          "musicas/:parent_id/versoes" => "versoes", "ministerios/:parent_id/membros" => "membros" }.each do |path, resource|
          options = { defaults: { resource: resource } }
          # The typed music GET routes above serve the catalog and its details.
          unless resource == "musicas"
            get path, to: "#{target}#index", **options
            get "#{path}/:id", to: "#{target}#show", **options
          end
          post path, to: "#{target}#create", **options
          patch "#{path}/:id", to: "#{target}#update", **options
          delete "#{path}/:id", to: "#{target}#destroy", **options
        end

        get "relatorios/:kind", to: "#{target}#report", constraints: { kind: /mais_tocadas|mais_escalas|musicas_esquecidas|por_instrumento/ }
        get "notificacoes", to: "#{target}#events"
        get "app_update", to: "#{target}#app_update"
        get "media/:token", to: "#{target}#media", constraints: { token: /[^\/]+/ }
        # When installed, the mobile integration owns /api. Prevent access to the old token lookup endpoints.
        match "*unmatched", to: "#{target}#missing", via: :all
      end
    end
  end
end
