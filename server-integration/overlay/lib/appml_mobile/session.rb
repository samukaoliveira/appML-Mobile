module AppmlMobile
  class Session < ActiveRecord::Base
    self.table_name = "appml_mobile_sessions"
    belongs_to :usuario, class_name: "::Usuario"
  end
end
