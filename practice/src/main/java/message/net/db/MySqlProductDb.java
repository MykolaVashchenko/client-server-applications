package message.net.db;

import message.net.core.Product;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySqlProductDb implements ProductDb {

    private final Connection connection;

    public MySqlProductDb(String dbUrl, String username, String password) {
        try {
            this.connection = DriverManager.getConnection(dbUrl, username, password);
        } catch (SQLException e) {
            throw new RuntimeException("Can't create MySQL DB", e);
        }

        init();
    }

    @Override
    public int insert(Product product) {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO product(name, category, quantity, price) VALUES (?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, product.getName());
            ps.setString(2, product.getCategory());
            ps.setInt(3, product.getQuantity());
            ps.setDouble(4, product.getPrice());

            int inserted = ps.executeUpdate();
            if (inserted < 1) {
                throw new RuntimeException("Insert failed");
            }

            ResultSet generatedKeys = ps.getGeneratedKeys();
            if (generatedKeys.next()) {
                return generatedKeys.getInt(1);
            }
            throw new RuntimeException("Insert failed");
        } catch (SQLException e) {
            throw new RuntimeException("Can't insert product: " + product, e);
        }
    }

    @Override
    public int count() {
        try (PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM product")) {
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Can't count products", e);
        }
    }

    @Override
    public List<Product> getAll() {
        try (PreparedStatement ps = connection.prepareStatement("SELECT * FROM product")) {
            List<Product> products = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
            return products;
        } catch (SQLException e) {
            throw new RuntimeException("Can't get products", e);
        }
    }

    @Override
    public Optional<Product> getById(int id) {
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT * FROM product WHERE id = ?")) {
            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Can't get product by id: " + id, e);
        }
    }

    @Override
    public int update(Product product) {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE product SET name = ?, category = ?, quantity = ?, price = ? WHERE id = ?")) {

            ps.setString(1, product.getName());
            ps.setString(2, product.getCategory());
            ps.setInt(3, product.getQuantity());
            ps.setDouble(4, product.getPrice());
            ps.setInt(5, product.getId());

            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Can't update product: " + product, e);
        }
    }

    @Override
    public int deleteById(int id) {
        try (PreparedStatement ps = connection.prepareStatement(
                "DELETE FROM product WHERE id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Can't delete product by id: " + id, e);
        }
    }

    @Override
    public int deleteAll() {
        try (PreparedStatement ps = connection.prepareStatement("DELETE FROM product")) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Can't delete products", e);
        }
    }

    @Override
    public List<Product> search(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("SELECT * FROM product WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilterConditions(sql, params, filter);
        sql.append(" LIMIT ? OFFSET ?");
        params.add(filter.getPageSize());
        params.add(filter.getPage() * filter.getPageSize());

        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            setParams(ps, params);
            List<Product> products = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
            return products;
        } catch (SQLException e) {
            throw new RuntimeException("Can't search products", e);
        }
    }

    @Override
    public int countByFilter(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM product WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilterConditions(sql, params, filter);

        try (PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            setParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new RuntimeException("Can't count products by filter", e);
        }
    }

    private void appendFilterConditions(StringBuilder sql, List<Object> params, ProductFilter filter) {
        if (filter.getName() != null) {
            sql.append(" AND name LIKE ?");
            params.add("%" + filter.getName() + "%");
        }
        if (filter.getCategory() != null) {
            sql.append(" AND category = ?");
            params.add(filter.getCategory());
        }
        if (filter.getMinQuantity() != null) {
            sql.append(" AND quantity >= ?");
            params.add(filter.getMinQuantity());
        }
        if (filter.getMaxQuantity() != null) {
            sql.append(" AND quantity <= ?");
            params.add(filter.getMaxQuantity());
        }
        if (filter.getMinPrice() != null) {
            sql.append(" AND price >= ?");
            params.add(filter.getMinPrice());
        }
        if (filter.getMaxPrice() != null) {
            sql.append(" AND price <= ?");
            params.add(filter.getMaxPrice());
        }
    }

    private void setParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private Product mapRow(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("category"),
                rs.getInt("quantity"),
                rs.getDouble("price")
        );
    }

    private void init() {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS product (
                        id INTEGER PRIMARY KEY AUTO_INCREMENT,
                        name VARCHAR(100) NOT NULL,
                        category VARCHAR(50) NOT NULL,
                        quantity INT NOT NULL,
                        price DOUBLE NOT NULL
                    )
                    """);
        } catch (SQLException e) {
            throw new RuntimeException("Exception while DB init", e);
        }
    }

}