require "devise/orm/active_record"
Devise.setup do |config|
  config.mailer_sender = "test@example.test"
  config.secret_key = Rails.application.secret_key_base
  config.parent_controller = "ActionController::Base"
end
