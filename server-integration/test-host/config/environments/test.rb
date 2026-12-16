Rails.application.configure do
  config.eager_load = false
  config.action_dispatch.show_exceptions = :none
  config.active_storage.service = :test
  config.action_mailer.delivery_method = :test
  config.action_mailer.default_url_options = { host: "example.test" }
  config.action_controller.allow_forgery_protection = false
end
