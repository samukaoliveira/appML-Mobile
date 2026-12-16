require "jwt"
require "digest"
require "securerandom"
require "openssl"
require "json"
require "bigdecimal"
require "set"
require "uri"
require_relative "appml_mobile/session"
require_relative "appml_mobile/event"
require_relative "appml_mobile/payment_audit"
require_relative "appml_mobile/account_audit"
require_relative "appml_mobile/hooks"
require_relative "appml_mobile/policies"
require_relative "appml_mobile/serialization"
require_relative "appml_mobile/services"
require_relative "appml_mobile/api_controller"
require_relative "appml_mobile/routes"

Rails.application.config.to_prepare do
  AppmlMobile::Hooks.install
end
