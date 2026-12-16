module AppmlMobile
  class Event < ActiveRecord::Base
    self.table_name = "appml_mobile_events"
    belongs_to :usuario, class_name: "::Usuario"
  end
end
