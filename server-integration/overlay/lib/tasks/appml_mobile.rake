namespace :appml_mobile do
  desc "Generate configured monthly charges for active members, idempotently"
  task monthly: :environment do
    AppmlMobile::Services.run_monthly
  end
end
