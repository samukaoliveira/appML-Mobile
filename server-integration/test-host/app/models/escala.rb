class Escala < ApplicationRecord
  belongs_to :ministerio
  has_many :escalas_musicas
  validates :nome, :data, presence: true

  def funcao_do_membro(id)
    fields = %i[baterista baixista tecladista guitarrista violonista saxofonista vocalista vocalista_2 vocalista_3 vocalista_4]
    fields.find { |field| public_send(field).to_s == id.to_s }&.to_s || "Não está nesta escala"
  end
end
