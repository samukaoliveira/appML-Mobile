class Musica < ApplicationRecord
  has_many :versao, class_name: "Versao"
  validates :nome, :interprete, presence: true
end
