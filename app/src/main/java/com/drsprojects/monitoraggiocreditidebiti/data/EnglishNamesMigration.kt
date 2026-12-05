package com.drsprojects.monitoraggiocreditidebiti.data

import androidx.room.RenameColumn
import androidx.room.RenameTable
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migration 6 -> 7: tables, columns and stored values were originally named in Italian.
 * The Italian literals below refer to that old schema.
 */
@RenameTable.Entries(
    RenameTable(fromTableName = "posizioni", toTableName = "positions"),
    RenameTable(fromTableName = "pagamenti", toTableName = "payments"),
)
@RenameColumn.Entries(
    RenameColumn(tableName = "posizioni", fromColumnName = "tipo", toColumnName = "type"),
    RenameColumn(tableName = "posizioni", fromColumnName = "nome", toColumnName = "name"),
    RenameColumn(tableName = "posizioni", fromColumnName = "controparte", toColumnName = "counterparty"),
    RenameColumn(tableName = "posizioni", fromColumnName = "capitale", toColumnName = "principal"),
    RenameColumn(tableName = "posizioni", fromColumnName = "tassoAnnuo", toColumnName = "annualRate"),
    RenameColumn(tableName = "posizioni", fromColumnName = "durataMesi", toColumnName = "termMonths"),
    RenameColumn(tableName = "posizioni", fromColumnName = "dataInizio", toColumnName = "startDate"),
    RenameColumn(tableName = "posizioni", fromColumnName = "note", toColumnName = "notes"),
    RenameColumn(tableName = "posizioni", fromColumnName = "pagamentoAutomatico", toColumnName = "autoPay"),
    RenameColumn(tableName = "posizioni", fromColumnName = "categoria", toColumnName = "category"),
    RenameColumn(tableName = "posizioni", fromColumnName = "dataPrimaRata", toColumnName = "firstDueDate"),
    RenameColumn(tableName = "posizioni", fromColumnName = "speseIniziali", toColumnName = "upfrontFees"),
    RenameColumn(tableName = "posizioni", fromColumnName = "speseRata", toColumnName = "installmentFee"),
    RenameColumn(tableName = "posizioni", fromColumnName = "variazioni", toColumnName = "rateChanges"),
    RenameColumn(tableName = "posizioni", fromColumnName = "versamenti", toColumnName = "prepayments"),
    RenameColumn(tableName = "posizioni", fromColumnName = "archiviata", toColumnName = "archived"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "posizioneId", toColumnName = "positionId"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "numeroRata", toColumnName = "installmentNumber"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "dataPagamento", toColumnName = "paidOn"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "importo", toColumnName = "amount"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "automatico", toColumnName = "automatic"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "parziale", toColumnName = "partial"),
    RenameColumn(tableName = "pagamenti", fromColumnName = "annullato", toColumnName = "voided"),
)
class EnglishNamesMigration : AutoMigrationSpec {

    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "UPDATE positions SET type = CASE type " +
                "WHEN 'DEBITO' THEN 'DEBT' WHEN 'CREDITO' THEN 'CREDIT' ELSE type END",
        )
        db.execSQL(
            "UPDATE positions SET category = CASE category " +
                "WHEN 'MUTUO' THEN 'MORTGAGE' " +
                "WHEN 'PRESTITO_PERSONALE' THEN 'PERSONAL_LOAN' " +
                "WHEN 'ACQUISTO_RATEALE' THEN 'INSTALLMENT_PURCHASE' " +
                "WHEN 'PRESTITO_FAMILIARE' THEN 'FAMILY_LOAN' " +
                "WHEN 'ALTRO' THEN 'OTHER' ELSE category END",
        )
        db.execSQL(
            "UPDATE positions SET prepayments = " +
                "REPLACE(REPLACE(prepayments, 'RIDUCI_DURATA', 'REDUCE_TERM'), 'RIDUCI_RATA', 'REDUCE_PAYMENT')",
        )
    }
}
