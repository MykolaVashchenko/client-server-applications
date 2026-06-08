package message.net.service;

import message.net.core.Product;
import message.net.db.ProductDb;
import message.net.db.ProductFilter;

import java.util.List;
import java.util.Optional;

public class ProductService {

    private ProductDb db;

    public ProductService(ProductDb db) {
        this.db = db;
    }

    public void insert(Product product) {
        if (product.getName() == null || product.getName().isEmpty()) {
            throw new IllegalArgumentException("Product name is empty");
        }
        if (product.getPrice() <= 0) {
            throw new IllegalArgumentException("Price must be > 0");
        }
        if (product.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity mustn't be < 0");
        }

        db.insert(product);
    }

    public void update(Product product) {
        if (product.getId() == null) {
            throw new IllegalArgumentException("No id for update");
        }

        if (product.getName() == null || product.getName().isEmpty()) {
            throw new IllegalArgumentException("Product name is empty");
        }
        if (product.getPrice() <= 0) {
            throw new IllegalArgumentException("Price must be > 0");
        }
        if (product.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity mustn't be < 0");
        }

        db.update(product);
    }

    public Optional<Product> getById(int id) {
        return db.getById(id);
    }

    public boolean deleteById(int id) {
        int deletedRows = db.deleteById(id);
        if (deletedRows > 0) {
            return true;
        } else {
            return false;
        }
    }

    public PageResult<Product> search(ProductFilter filter) {
        List<Product> items = db.search(filter);
        int totalItems = db.countByFilter(filter);

        int pageSize = filter.getPageSize();
        int totalPages = totalItems / pageSize;

        if (totalItems % pageSize != 0) {
            totalPages = totalPages + 1;
        }

        return new PageResult<>(items, totalItems, totalPages, filter.getPage());
    }


    public Product getByName(String name) {
        ProductFilter filter = new ProductFilter();
        filter.setName(name);
        List<Product> results = db.search(filter);

        for (Product p : results) {
            if (p.getName().equals(name)) {
                return p;
            }
        }

        throw new IllegalArgumentException("There is no product with name '" + name + "'");
    }

    public void updateQuantity(String name, int delta) {
        Product product = getByName(name);

        int currentQuantity = product.getQuantity();
        product.setQuantity(currentQuantity + delta);

        update(product);
    }

    public void updatePrice(String name, double newPrice) {
        Product product = getByName(name);
        product.setPrice(newPrice);
        update(product);
    }

    public void updateCategory(String name, String newCategory) {
        Product product = getByName(name);
        product.setCategory(newCategory);
        update(product);
    }
}