# Synthetic contract host for automated tests.
ActiveRecord::Schema[7.2].define(version: 2026_01_01_000000) do
  create_table :usuarios do |t|
    t.string :nome
    t.string :email, null: false, default: ""
    t.string :encrypted_password, null: false, default: ""
    t.string :role, default: "usuario"
    t.boolean :ativo
    t.string :reset_password_token
    t.datetime :reset_password_sent_at
    t.timestamps
  end
  add_index :usuarios, :email, unique: true
  add_index :usuarios, :reset_password_token, unique: true
  create_table :ministerios do |t|
    t.string :nome
    t.integer :lider
    t.integer :administrador
    t.timestamps
  end
  create_table :membros do |t|
    t.bigint :usuario_id, null: false
    t.bigint :ministerio_id, null: false
    t.timestamps
  end
  create_table :escalas do |t|
    t.string :nome
    t.date :data
    t.time :hora
    t.bigint :ministerio_id
    %i[baterista baixista tecladista guitarrista violonista saxofonista vocalista].each { |f| t.string f }
    %i[vocalista_2 vocalista_3 vocalista_4].each { |f| t.bigint f }
    %i[musica1 musica2 musica3 musica4].each { |f| t.integer f }
    t.string :obs
    t.string :outros
    t.timestamps
  end
  create_table :escalas_musicas, id: false do |t|
    t.bigint :escala_id
    t.bigint :musica_id
    t.bigint :versao_id
    t.string :tom
  end
  create_table :musicas do |t|
    %i[nome interprete tom_original ultimo_tom_tocado obs].each { |f| t.string f }
    t.integer :bmp_original
    t.integer :ultimo_bpm_tocado
    t.timestamps
  end
  create_table :versaos do |t|
    t.string :nome
    t.string :link_youtube
    t.bigint :musica_id
    t.timestamps
  end
  create_table :mensalidades do |t|
    t.integer :mes
    t.integer :ano
    t.bigint :membro_id, null: false
    t.string :status, default: "pendente"
    t.decimal :valor
    t.timestamps
  end
  create_table :tipo_skills do |t|
    t.string :nome
    t.timestamps
  end
  create_table :tipo_skills_usuarios, id: false do |t|
    t.bigint :tipo_skill_id
    t.bigint :usuario_id
  end
  create_table :active_storage_blobs do |t|
    t.string :key, null: false
    t.string :filename, null: false
    t.string :content_type
    t.text :metadata
    t.string :service_name, null: false
    t.bigint :byte_size, null: false
    t.string :checksum
    t.datetime :created_at, null: false
  end
  add_index :active_storage_blobs, :key, unique: true
  create_table :active_storage_attachments do |t|
    t.string :name, null: false
    t.string :record_type, null: false
    t.bigint :record_id, null: false
    t.bigint :blob_id, null: false
    t.datetime :created_at, null: false
  end
  add_index :active_storage_attachments, %i[record_type record_id name blob_id], unique: true, name: "index_storage_attachments_unique"
  create_table :active_storage_variant_records do |t|
    t.bigint :blob_id, null: false
    t.string :variation_digest, null: false
  end
end
