#!/usr/bin/env ruby
require "fileutils"
require "pathname"

abort "Uso: ruby server-integration/bin/install.rb /caminho/para/appML" unless ARGV.size == 1
target = Pathname.new(ARGV.first).realpath
overlay = Pathname.new(__dir__).join("../overlay").realpath
%w[Gemfile config/routes.rb app/models/escala.rb db/schema.rb].each do |path|
  abort "Projeto Rails incompatível. Ausente #{path}" unless target.join(path).file?
end
files = Dir.glob(overlay.join("**/*").to_s).select { |p| File.file?(p) }
pairs = files.map { |p| [Pathname.new(p), target.join(Pathname.new(p).relative_path_from(overlay))] }
pairs.each do |src, dest|
  parent = dest.dirname
  until parent == target
    abort "Destino contém link simbólico: #{parent}" if parent.symlink?
    parent = parent.parent
  end
  abort "Destino contém link simbólico: #{dest}" if dest.symlink?
  abort "Arquivo existente diferente: #{dest}" if dest.exist? && (!dest.file? || File.binread(src) != File.binread(dest))
end
routes = target.join("config/routes.rb")
abort "Rotas não podem ser links simbólicos" if routes.symlink?
original = routes.read
marker = "Rails.application.routes.draw do"
abort "Estrutura de rotas desconhecida" unless original.scan(marker).size == 1
mount = "  scope \"/api\", as: \"appml_mobile_api\" do\n    AppmlMobile::Routes.draw(self)\n  end"
updated = original.include?(mount) ? original : original.sub(marker, "#{marker}\n#{mount}")
schedule = target.join("config/schedule.rb")
abort "Agendamento não pode ser link simbólico" if schedule.symlink?
schedule_text = schedule.file? ? schedule.read : nil
legacy = /every '0 0 1 \* \*' do\s+runner "MensalidadeJob\.perform_later"\s+end/
replacement = <<~TEXT.rstrip
  every 1.day, at: "12:10 pm" do
    rake "appml_mobile:monthly"
  end
TEXT
if schedule_text && schedule_text.include?("MensalidadeJob.perform_later")
  abort "Agendamento legado desconhecido. Revise config/schedule.rb" unless schedule_text.match?(legacy)
  schedule_text = schedule_text.sub(legacy, replacement)
end
pairs.each do |src, dest|
  FileUtils.mkdir_p(dest.dirname)
  FileUtils.cp(src, dest) unless dest.exist?
end
routes.write(updated) unless updated == original
schedule.write(schedule_text) if schedule_text && schedule.file?
puts "Integração copiada. Configure as variáveis, revise os dados e execute as migrações."
puts "Agendamento diário idempotente preparado." if schedule_text&.include?('rake "appml_mobile:monthly"')
