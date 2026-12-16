class Ministerio < ApplicationRecord
  has_many :membros
  has_many :escalas
  validates :nome, :lider, presence: true
end
