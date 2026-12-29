using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace ElectricalPOS.Migrations
{
    /// <inheritdoc />
    public partial class PreserveOriginalSypItemDiscount : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<decimal>(
                name: "OriginalSYPDiscountAmount",
                table: "SaleItems",
                type: "decimal(18,2)",
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "OriginalSYPDiscountAmount",
                table: "SaleItems");
        }
    }
}
