    package message.net.db;

    import message.net.core.Product;
    import message.net.service.PageResult;
    import message.net.service.ProductService;
    import org.junit.jupiter.api.AfterEach;
    import org.junit.jupiter.api.BeforeEach;
    import org.junit.jupiter.api.Test;

    import static org.junit.jupiter.api.Assertions.*;

    class ProductServiceTest {

        private ProductDb db;
        private ProductService productService;

        @BeforeEach
        void setup() {
            String dbUrl = "jdbc:mysql://localhost:3306/store_db";
            db = new MySqlProductDb(dbUrl, "root", "root");

            productService = new ProductService(db);
            db.deleteAll();
            productService.insert(new Product("Apple", "Fruits", 100, 15.5));
            productService.insert(new Product("Banana", "Fruits", 50, 20.0));
            productService.insert(new Product("Milk", "Dairy", 10, 40.0));
            productService.insert(new Product("Bread", "Bakery", 20, 25.0));
        }

        @AfterEach
        void cleanUp() {
            db.deleteAll();
        }

        @Test
        void shouldReturnInsertedProductWhenSearchedByName() {
            Product newProduct = new Product("Chocolate", "Sweets", 30, 50.0);
            productService.insert(newProduct);

            Product found = productService.getByName("Chocolate");

            assertNotNull(found);
            assertEquals("Chocolate", found.getName());
            assertEquals("Sweets", found.getCategory());
        }

        @Test
        void shouldUpdateProductFieldsWhenUpdateIsCalled() {
            Product apple = productService.getByName("Apple");

            apple.setPrice(18.0);
            apple.setQuantity(120);
            productService.update(apple);

            Product updatedApple = productService.getByName("Apple");
            assertEquals(18.0, updatedApple.getPrice());
            assertEquals(120, updatedApple.getQuantity());
        }

        @Test
        void shouldDeleteProductWhenValidIdIsProvided() {
            int appleId = productService.getByName("Apple").getId();

            boolean deleted = productService.deleteById(appleId);
            assertTrue(deleted);

            try {
                productService.getByName("Apple");
                fail("Product wasn't deleted");
            } catch (IllegalArgumentException e) {
            }
        }

        @Test
        void shouldReturnProductsWhenFilteredByCategory() {
            ProductFilter filter = new ProductFilter();
            filter.setCategory("Fruits");

            PageResult<Product> result = productService.search(filter);

            assertEquals(2, result.getTotalItems());
        }

        @Test
        void shouldReturnSpecificProductWhenCategoryAndMinPriceAreProvided() {
            ProductFilter filter = new ProductFilter();
            filter.setCategory("Fruits");
            filter.setMinPrice(18.0);

            PageResult<Product> result = productService.search(filter);

            assertEquals(1, result.getTotalItems());
            assertEquals("Banana", result.getItems().get(0).getName());
        }

        @Test
        void shouldReturnProductsWhenQuantityRangeIsProvided() {
            ProductFilter filter = new ProductFilter();
            filter.setMinQuantity(15);
            filter.setMaxQuantity(60);

            PageResult<Product> result = productService.search(filter);

            assertEquals(2, result.getTotalItems());
        }


        @Test
        void shouldThrowExceptionWhenPriceIsNegative() {
            Product badProduct = new Product("Snickers", "Sweets", 10, -5.0);

            try {
                productService.insert(badProduct);
                fail("Error, product with negative price was saved");
            } catch (IllegalArgumentException e) {
                assertTrue(e.getMessage().contains("Price"));
            }
        }
    }