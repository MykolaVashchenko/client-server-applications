package message.net.db;

import message.net.core.Product;

import java.util.List;
import java.util.Optional;

public interface ProductDb {
    int insert(Product product);
    int count();
    List<Product> getAll();
    Optional<Product> getById(int id);
    int update(Product product);
    int deleteById(int id);
    int deleteAll();
    List<Product> search(ProductFilter filter);
    int countByFilter(ProductFilter filter);
}