class AddAppmlMobileIntegration < ActiveRecord::Migration[7.2]
  def up
    # Existing duplicates require an explicit reconciliation before uniqueness can be enforced.
    { membros: %w[ministerio_id usuario_id], mensalidades: %w[membro_id mes ano] }.each do |table, keys|
      duplicates = connection.select_value("SELECT 1 FROM #{table} GROUP BY #{keys.join(', ')} HAVING COUNT(*) > 1 LIMIT 1")
      raise "Reconcile duplicate #{table} records before installing AppML Mobile" if duplicates
      add_index table, keys, unique: true, name: "idx_appml_unique_#{table}"
    end
    add_column :escalas, :lock_version, :integer, null: false, default: 0
    add_column :escalas_musicas, :posicao, :integer
    execute <<~SQL
      WITH ordered AS (
        SELECT em.ctid, ROW_NUMBER() OVER (
          PARTITION BY em.escala_id ORDER BY
          CASE WHEN em.musica_id = e.musica1 THEN 1 WHEN em.musica_id = e.musica2 THEN 2
               WHEN em.musica_id = e.musica3 THEN 3 WHEN em.musica_id = e.musica4 THEN 4 ELSE 5 END,
          em.musica_id, em.versao_id, em.ctid
        ) AS n
        FROM escalas_musicas em JOIN escalas e ON e.id = em.escala_id
      )
      UPDATE escalas_musicas em SET posicao = ordered.n FROM ordered WHERE em.ctid = ordered.ctid
    SQL
    create_table :appml_mobile_sessions do |t|
      t.references :usuario, null: false, foreign_key: true
      t.string :token_digest, null: false
      t.datetime :expires_at, null: false
      t.timestamps
    end
    add_index :appml_mobile_sessions, :token_digest, unique: true
    create_table :appml_mobile_events do |t|
      t.references :usuario, null: false, foreign_key: true
      t.bigint :escala_id, null: false
      t.string :tipo, null: false
      t.date :data
      t.timestamps
    end
    add_index :appml_mobile_events, [:usuario_id, :id]
    create_table :appml_mobile_account_audits do |t|
      t.bigint :usuario_id, null: false
      t.bigint :actor_id, null: false
      t.string :acao, null: false
      t.timestamps
    end
    create_table :appml_mobile_payment_audits do |t|
      t.bigint :mensalidade_id, null: false
      t.bigint :usuario_id, null: false
      t.string :from_status, null: false
      t.string :to_status, null: false
      t.timestamps
    end
  end

  def down
    drop_table :appml_mobile_account_audits
    drop_table :appml_mobile_payment_audits
    drop_table :appml_mobile_events
    drop_table :appml_mobile_sessions
    remove_column :escalas_musicas, :posicao
    remove_column :escalas, :lock_version
    remove_index :mensalidades, name: "idx_appml_unique_mensalidades"
    remove_index :membros, name: "idx_appml_unique_membros"
  end
end
