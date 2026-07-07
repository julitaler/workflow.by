package org.example.gateway.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Данные, извлечённые из самого документа (счёта-акта) для наполнения JSON-обёртки
 * отправляемого пакета.
 *
 * <p>Состоит из «шапки» документа (номер, дата, период, реквизиты клиента) и списка
 * строк начислений {@link InvoiceLine} — по одной на каждую пару «ставка НДС / ОКЭД».
 * Заполняется {@code InvoiceParser} из текста документа.
 */
public class ExtractedInvoice {

    private String invoiceNumber;
    private String invoiceDate;
    private String periodFrom;
    private String periodTo;
    private String clientName;
    private String clientUnp;
    private String account;
    private String contractNumber;
    private String contractDate;
    private BigDecimal totalNoVat;
    private BigDecimal totalVat;
    private BigDecimal totalWithVat;
    private final List<InvoiceLine> lines = new ArrayList<>();

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public String getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(String invoiceDate) {
        this.invoiceDate = invoiceDate;
    }

    public String getPeriodFrom() {
        return periodFrom;
    }

    public void setPeriodFrom(String periodFrom) {
        this.periodFrom = periodFrom;
    }

    public String getPeriodTo() {
        return periodTo;
    }

    public void setPeriodTo(String periodTo) {
        this.periodTo = periodTo;
    }

    public String getClientName() {
        return clientName;
    }

    public void setClientName(String clientName) {
        this.clientName = clientName;
    }

    public String getClientUnp() {
        return clientUnp;
    }

    public void setClientUnp(String clientUnp) {
        this.clientUnp = clientUnp;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public String getContractNumber() {
        return contractNumber;
    }

    public void setContractNumber(String contractNumber) {
        this.contractNumber = contractNumber;
    }

    public String getContractDate() {
        return contractDate;
    }

    public void setContractDate(String contractDate) {
        this.contractDate = contractDate;
    }

    public BigDecimal getTotalNoVat() {
        return totalNoVat;
    }

    public void setTotalNoVat(BigDecimal totalNoVat) {
        this.totalNoVat = totalNoVat;
    }

    public BigDecimal getTotalVat() {
        return totalVat;
    }

    public void setTotalVat(BigDecimal totalVat) {
        this.totalVat = totalVat;
    }

    public BigDecimal getTotalWithVat() {
        return totalWithVat;
    }

    public void setTotalWithVat(BigDecimal totalWithVat) {
        this.totalWithVat = totalWithVat;
    }

    /** @return строки начислений (по ставке НДС / ОКЭД); список неизменяемый. */
    public List<InvoiceLine> getLines() {
        return Collections.unmodifiableList(lines);
    }

    public void addLine(InvoiceLine line) {
        lines.add(line);
    }
}
