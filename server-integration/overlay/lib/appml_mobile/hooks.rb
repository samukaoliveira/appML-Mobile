module AppmlMobile
  module Hooks
    def self.install
      return if ::Escala._update_callbacks.any? { |callback| callback.filter == :appml_mobile_record_event }
      ::Escala.class_eval do
        after_create :appml_mobile_created_event
        after_update :appml_mobile_record_event
        private
        def appml_mobile_created_event
          AppmlMobile::Services.record_event(self, "criada")
        end
        def appml_mobile_record_event
          AppmlMobile::Services.record_event(self, "alterada")
        end
      end
    end
  end
end
