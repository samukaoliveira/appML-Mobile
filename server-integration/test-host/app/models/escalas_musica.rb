class EscalasMusica < ApplicationRecord
  self.primary_key = nil
  belongs_to :escala
  belongs_to :musica, optional: true
  belongs_to :versao, optional: true
end
