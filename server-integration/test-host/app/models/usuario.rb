class Usuario < ApplicationRecord
  devise :database_authenticatable, :validatable, :recoverable
  has_and_belongs_to_many :tipo_skills, join_table: "tipo_skills_usuarios"
  validates :nome, presence: true
  validates :role, inclusion: { in: %w[admin moderador usuario] }

  def admin?
    role == "admin"
  end
end
