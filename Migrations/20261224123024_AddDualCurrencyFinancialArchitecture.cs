using System;
using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace ElectricalPOS.Migrations
{
    /// <inheritdoc />
    public partial class AddDualCurrencyFinancialArchitecture : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<decimal>(
                name: "ExchangeRateAtSale",
                table: "Sales",
                type: "decimal(18,6)",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "InvoiceCurrency",
                table: "Sales",
                type: "nvarchar(3)",
                maxLength: 3,
                nullable: false,
                defaultValue: "USD");

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPTotal",
                table: "Sales",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPTotalPrice",
                table: "SaleItems",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPUnitPrice",
                table: "SaleItems",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "ExchangeRateAtSale",
                table: "Invoices",
                type: "decimal(18,6)",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "InvoiceCurrency",
                table: "Invoices",
                type: "nvarchar(3)",
                maxLength: 3,
                nullable: false,
                defaultValue: "USD");

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPTotal",
                table: "Invoices",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPTotalPrice",
                table: "InvoiceItems",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPUnitPrice",
                table: "InvoiceItems",
                type: "decimal(18,2)",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "Currency",
                table: "CashTransactions",
                type: "nvarchar(3)",
                maxLength: 3,
                nullable: false,
                defaultValue: "USD");

            migrationBuilder.AddColumn<decimal>(
                name: "ExchangeRateAtTransaction",
                table: "CashTransactions",
                type: "decimal(18,6)",
                nullable: true);

            migrationBuilder.AddColumn<decimal>(
                name: "OriginalAmount",
                table: "CashTransactions",
                type: "decimal(18,2)",
                nullable: false,
                defaultValue: 0m);

            migrationBuilder.CreateTable(
                name: "CustomerPayments",
                columns: table => new
                {
                    Id = table.Column<int>(type: "int", nullable: false)
                        .Annotation("SqlServer:Identity", "1, 1"),
                    SaleId = table.Column<int>(type: "int", nullable: false),
                    OriginalAmount = table.Column<decimal>(type: "decimal(18,2)", nullable: false),
                    PaymentCurrency = table.Column<string>(type: "nvarchar(3)", maxLength: 3, nullable: false),
                    ExchangeRateAtPayment = table.Column<decimal>(type: "decimal(18,6)", nullable: false),
                    AmountInUSD = table.Column<decimal>(type: "decimal(18,2)", nullable: false),
                    PaymentDate = table.Column<DateTime>(type: "datetime2", nullable: false),
                    AccountantId = table.Column<int>(type: "int", nullable: false),
                    PaymentMethod = table.Column<string>(type: "nvarchar(100)", maxLength: 100, nullable: true)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_CustomerPayments", x => x.Id);
                    table.ForeignKey(
                        name: "FK_CustomerPayments_Sales_SaleId",
                        column: x => x.SaleId,
                        principalTable: "Sales",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_CustomerPayments_Users_AccountantId",
                        column: x => x.AccountantId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.CreateTable(
                name: "ExchangeRates",
                columns: table => new
                {
                    Id = table.Column<int>(type: "int", nullable: false)
                        .Annotation("SqlServer:Identity", "1, 1"),
                    USDToSYP = table.Column<decimal>(type: "decimal(18,6)", nullable: false),
                    EffectiveAt = table.Column<DateTime>(type: "datetime2", nullable: false),
                    CreatedAt = table.Column<DateTime>(type: "datetime2", nullable: false),
                    CreatedByUserId = table.Column<int>(type: "int", nullable: false),
                    IsActive = table.Column<bool>(type: "bit", nullable: false)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_ExchangeRates", x => x.Id);
                    table.ForeignKey(
                        name: "FK_ExchangeRates_Users_CreatedByUserId",
                        column: x => x.CreatedByUserId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Restrict);
                });

            migrationBuilder.CreateIndex(
                name: "IX_CustomerPayments_AccountantId",
                table: "CustomerPayments",
                column: "AccountantId");

            migrationBuilder.CreateIndex(
                name: "IX_CustomerPayments_SaleId",
                table: "CustomerPayments",
                column: "SaleId");

            migrationBuilder.CreateIndex(
                name: "IX_ExchangeRates_CreatedByUserId",
                table: "ExchangeRates",
                column: "CreatedByUserId");

            migrationBuilder.Sql(@"
UPDATE CashTransactions
SET Currency = 'USD',
    OriginalAmount = Amount,
    ExchangeRateAtTransaction = NULL;
");
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropTable(
                name: "CustomerPayments");

            migrationBuilder.DropTable(
                name: "ExchangeRates");

            migrationBuilder.DropColumn(
                name: "ExchangeRateAtSale",
                table: "Sales");

            migrationBuilder.DropColumn(
                name: "InvoiceCurrency",
                table: "Sales");

            migrationBuilder.DropColumn(
                name: "OriginalSYPTotal",
                table: "Sales");

            migrationBuilder.DropColumn(
                name: "OriginalSYPTotalPrice",
                table: "SaleItems");

            migrationBuilder.DropColumn(
                name: "OriginalSYPUnitPrice",
                table: "SaleItems");

            migrationBuilder.DropColumn(
                name: "ExchangeRateAtSale",
                table: "Invoices");

            migrationBuilder.DropColumn(
                name: "InvoiceCurrency",
                table: "Invoices");

            migrationBuilder.DropColumn(
                name: "OriginalSYPTotal",
                table: "Invoices");

            migrationBuilder.DropColumn(
                name: "OriginalSYPTotalPrice",
                table: "InvoiceItems");

            migrationBuilder.DropColumn(
                name: "OriginalSYPUnitPrice",
                table: "InvoiceItems");

            migrationBuilder.DropColumn(
                name: "Currency",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "ExchangeRateAtTransaction",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "OriginalAmount",
                table: "CashTransactions");

        }
    }
}
