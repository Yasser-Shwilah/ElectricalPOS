using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace ElectricalPOS.Migrations
{
    /// <inheritdoc />
    public partial class AddShopExpenseManagement : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<string>(
                name: "ExpenseCategory",
                table: "CashTransactions",
                type: "nvarchar(100)",
                maxLength: 100,
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "PaidTo",
                table: "CashTransactions",
                type: "nvarchar(200)",
                maxLength: 200,
                nullable: true);

            migrationBuilder.AddColumn<int>(
                name: "RecordedByUserId",
                table: "CashTransactions",
                type: "int",
                nullable: true);

            migrationBuilder.AddColumn<string>(
                name: "ReferenceNumber",
                table: "CashTransactions",
                type: "nvarchar(100)",
                maxLength: 100,
                nullable: true);

            migrationBuilder.CreateIndex(
                name: "IX_CashTransactions_RecordedByUserId",
                table: "CashTransactions",
                column: "RecordedByUserId");

            migrationBuilder.AddForeignKey(
                name: "FK_CashTransactions_Users_RecordedByUserId",
                table: "CashTransactions",
                column: "RecordedByUserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_CashTransactions_Users_RecordedByUserId",
                table: "CashTransactions");

            migrationBuilder.DropIndex(
                name: "IX_CashTransactions_RecordedByUserId",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "ExpenseCategory",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "PaidTo",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "RecordedByUserId",
                table: "CashTransactions");

            migrationBuilder.DropColumn(
                name: "ReferenceNumber",
                table: "CashTransactions");
        }
    }
}
