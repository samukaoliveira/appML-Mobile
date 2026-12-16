class Versao < ApplicationRecord
  belongs_to :musica
  has_one_attached :arquivo_audio
  validates :nome, presence: true
end
