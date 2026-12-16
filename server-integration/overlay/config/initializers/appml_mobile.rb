Rails.application.config.filter_parameters += %i[senha_atual authorization token dados]
require Rails.root.join("lib/appml_mobile").to_s
