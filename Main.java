import java.util.Comparator;
import java.util.List;

public class Main {

    public record Product(String sku, String name, String category, double price, int stock, boolean active) {}

    public record Customer(String id, String name, String tier, int age, double totalSpent) {}

    private static Specification<Product> inCategory(String category) {
        return p -> p.category().equalsIgnoreCase(category);
    }

    private static Specification<Product> maxPrice(double max) {
        return p -> p.price() <= max;
    }

    private static Specification<Product> inStock() {
        return p -> p.stock() > 0;
    }

    private static Specification<Product> isActive() {
        return Product::active;
    }

    private static Specification<Customer> hasTier(String tier) {
        return c -> c.tier().equalsIgnoreCase(tier);
    }

    private static Specification<Customer> minSpent(double amount) {
        return c -> c.totalSpent() >= amount;
    }

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Fallo: " + msg);
        }
    }

    public static void main(String[] args) {
        List<Product> products = List.of(
                new Product("P01", "Teclado Mecánico", "Periféricos", 89.99, 15, true),
                new Product("P02", "Ratón Inalámbrico", "Periféricos", 45.50, 0, true),
                new Product("P03", "Monitor 27\"", "Pantallas", 299.00, 7, true),
                new Product("P04", "Alfombrilla XL", "Periféricos", 19.99, 30, true),
                new Product("P05", "Auriculares Pro", "Audio", 120.00, 4, true),
                new Product("P06", "Webcam HD", "Periféricos", 59.00, 12, false),
                new Product("P07", "Hub USB-C", "Periféricos", 39.00, 20, true)
        );

        // Regla: (Periféricos o Audio) y activo y en stock y precio <= 125
        Specification<Product> catalogRule = inCategory("Periféricos")
                .or(inCategory("Audio"))
                .and(isActive())
                .and(inStock())
                .and(maxPrice(125.0));

        var page0 = QueryEngine.query(
                products,
                catalogRule,
                new QueryEngine.PageRequest<>(0, 2, Comparator.comparingDouble(Product::price))
        );
        var page1 = QueryEngine.query(
                products,
                catalogRule,
                new QueryEngine.PageRequest<>(1, 2, Comparator.comparingDouble(Product::price))
        );
        var pageOut = QueryEngine.query(
                products,
                catalogRule,
                new QueryEngine.PageRequest<>(5, 2, Comparator.comparingDouble(Product::price))
        );

        check(page0.totalItems() == 4, "Deben coincidir 4 productos");
        check(page0.totalPages() == 2, "Deben existir 2 páginas");
        check(page0.items().size() == 2 && page0.items().get(0).sku().equals("P04"), "Primero más barato: P04");
        check(page0.hasNext() && !page0.hasPrevious(), "Página 0 tiene siguiente pero no anterior");
        check(page1.items().size() == 2 && page1.items().get(1).sku().equals("P05"), "Último de página 1: P05");
        check(!page1.hasNext() && page1.hasPrevious(), "Página 1 tiene anterior pero no siguiente");
        check(pageOut.items().isEmpty(), "Página fuera de rango retorna lista vacía");

        // Negación con not() sobre clientes
        List<Customer> customers = List.of(
                new Customer("C1", "Ana", "GOLD", 31, 1800.0),
                new Customer("C2", "Luis", "SILVER", 24, 450.0),
                new Customer("C3", "Marta", "GOLD", 40, 320.0),
                new Customer("C4", "Carlos", "PLATINUM", 29, 4100.0)
        );

        Specification<Customer> promoTarget = hasTier("GOLD").not().and(minSpent(400.0));
        var customerPage = QueryEngine.query(
                customers,
                promoTarget,
                new QueryEngine.PageRequest<>(0, 10, Comparator.comparing(Customer::name))
        );
        check(customerPage.totalItems() == 2, "Deben aplicar Carlos y Luis");
        check(customerPage.items().get(0).name().equals("Carlos"), "Ordenado alfabéticamente: Carlos primero");

        System.out.println("Productos filtrados página 0: " + page0.items());
        System.out.println("Clientes promo: " + customerPage.items());
        System.out.println("Todos los tests del Patrón Specification pasaron correctamente.");
    }
}
