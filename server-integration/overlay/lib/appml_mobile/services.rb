module AppmlMobile
  module Pix
    def self.tlv(tag, value)
      raise InvalidInput unless value.ascii_only? && value.bytesize <= 99
      "%s%02d%s" % [tag, value.bytesize, value]
    end

    def self.generate(charge)
      key = ENV["APPML_PIX_KEY"].to_s
      name = ENV["APPML_PIX_NAME"].to_s
      city = ENV["APPML_PIX_CITY"].to_s
      return nil if [key, name, city].any?(&:blank?) || !charge.valor || charge.valor <= 0
      return nil unless key.ascii_only? && name.ascii_only? && city.ascii_only?
      return nil unless name.bytesize <= 25 && city.bytesize <= 15 && key.bytesize <= 77
      amount = format("%.2f", charge.valor)
      return nil unless BigDecimal(amount) == charge.valor && "ML#{charge.id}".bytesize <= 25
      account = tlv("00", "br.gov.bcb.pix") + tlv("01", key)
      code = tlv("00", "01") + tlv("26", account) + tlv("52", "0000") + tlv("53", "986") +
        tlv("54", amount) + tlv("58", "BR") + tlv("59", name.upcase) + tlv("60", city.upcase) +
        tlv("62", tlv("05", "ML#{charge.id}")) + "6304"
      crc = 0xffff
      code.each_byte do |byte|
        crc ^= byte << 8
        8.times { crc = (crc & 0x8000) != 0 ? ((crc << 1) ^ 0x1021) & 0xffff : (crc << 1) & 0xffff }
      end
      code + "%04X" % crc
    end
  end

  module Services
    def self.record_event(scale, type)
      ids = ::Membro.where(ministerio_id: scale.ministerio_id).distinct.pluck(:usuario_id)
      now = Time.current
      rows = ids.map { |id| { usuario_id: id, escala_id: scale.id, tipo: type, data: scale.data, created_at: now, updated_at: now } }
      Event.insert_all!(rows) if rows.any?
    end

    def self.generate_charges(ministry, month, year, amount)
      month = Integer(month)
      year = Integer(year)
      value = BigDecimal(amount.to_s)
      raise InvalidInput unless (1..12).cover?(month) && (2000..2100).cover?(year) && value.finite? && value > 0 && value <= BigDecimal("9999999999.99") && value.round(2) == value
      members = ::Membro.joins(:usuario).where(ministerio_id: ministry.id, usuarios: { ativo: true })
      now = Time.current
      rows = members.pluck(:id).map do |id|
        { membro_id: id, mes: month, ano: year, valor: value, status: "pendente", created_at: now, updated_at: now }
      end
      ::Mensalidade.insert_all(rows, unique_by: "idx_appml_unique_mensalidades") if rows.any?
      rows.size
    rescue ArgumentError, TypeError
      raise InvalidInput
    end

    def self.run_monthly
      config = JSON.parse(ENV.fetch("APPML_MONTHLY_AMOUNTS"))
      zone = ActiveSupport::TimeZone[ENV.fetch("APPML_MONTHLY_TIME_ZONE")]
      raise InvalidInput unless zone
      today = Time.current.in_time_zone(zone).to_date
      raise InvalidInput unless config.is_a?(Hash) && config.any?
      config.each do |id, amount|
        generate_charges(::Ministerio.find(id), today.month, today.year, amount)
      end
    end

    def self.pay(charge, user)
      charge.with_lock do
        raise Conflict unless charge.status == "pendente"
        PaymentAudit.create!(mensalidade_id: charge.id, usuario_id: user.id, from_status: charge.status, to_status: "pago")
        charge.update!(status: "pago")
      end
    end
  end
end
