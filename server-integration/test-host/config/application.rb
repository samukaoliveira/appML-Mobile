require_relative "boot"
require "rails"
require "rails/test_unit/railtie"
require "active_record/railtie"
require "active_job/railtie"
require "action_controller/railtie"
require "action_mailer/railtie"
require "active_storage/engine"
require "devise"

module MobileIntegrationTestHost
  class Application < Rails::Application
    config.load_defaults 7.2
    config.eager_load = false
    config.secret_key_base = ENV.fetch("SECRET_KEY_BASE")
    config.active_job.queue_adapter = :test
    config.hosts.clear
  end
end
