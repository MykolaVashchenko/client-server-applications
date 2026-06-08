package message.net.core;

import message.net.service.PageResult;
import message.net.service.ProductService;
import message.net.db.ProductFilter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Store {
    private final ProductService productService;

    private final Set<String> availableGroups = new HashSet<>();

    public Store(ProductService productService) {
        this.productService = productService;
    }

    public synchronized String proccessCommand(MessagePOJO messagePOJO) {
        int commandType = messagePOJO.getCType();
        String payload = messagePOJO.getMessage();

        String[] words = payload.split(",");

        try {
            switch (commandType) {
                case MessagePOJO.GET_QUANTITY:
                    try {
                        Product p = productService.getByName(words[0]);
                        return String.valueOf(p.getQuantity());
                    } catch (IllegalArgumentException e) {
                        return "0";
                    }

                case MessagePOJO.WRITE_OFF:
                    int amountToSubtract = Integer.parseInt(words[1]);
                    Product p = productService.getByName(words[0]);

                    if (p.getQuantity() >= amountToSubtract) {
                        productService.updateQuantity(words[0], -amountToSubtract);
                        return "Items written off";
                    } else {
                        return "Not enough items";
                    }

                case MessagePOJO.ADD_QUANTITY:
                    int amountToAdd = Integer.parseInt(words[1]);
                    productService.updateQuantity(words[0], amountToAdd);
                    return "Items added";

                case MessagePOJO.ADD_GROUP:
                    availableGroups.add(words[0]);
                    return "Group added";

                case MessagePOJO.ADD_ITEM_TO_GROUP:
                    if (availableGroups.contains(words[1])) {
                        productService.updateCategory(words[0], words[1]);
                        return "Item added to group";
                    } else {
                        return "Group doesn't exist";
                    }

                case MessagePOJO.SET_PRICE:
                    double price = Double.parseDouble(words[1]);
                    productService.updatePrice(words[0], price);
                    return "Price set";

                case MessagePOJO.CREATE_PRODUCT:
                    String name = words[0];
                    String cat = words[1];
                    int qty = Integer.parseInt(words[2]);
                    double pr = Double.parseDouble(words[3]);

                    productService.insert(new Product(name, cat, qty, pr));
                    return "Product created successfully";

                case MessagePOJO.GET_PRODUCT:
                    int id = Integer.parseInt(words[0]);
                    return productService.getById(id)
                            .map(Product::toString)
                            .orElse("Product not found");

                case MessagePOJO.GET_ALL_PRODUCTS:
                    ProductFilter allFilter = new ProductFilter();
                    allFilter.setPageSize(1000);
                    List<Product> all = productService.search(allFilter).getItems();

                    if (all.isEmpty()) return "Store is empty";
                    return buildProductList(all);

                case MessagePOJO.UPDATE_PRODUCT:
                    int updId = Integer.parseInt(words[0]);
                    String updName = words[1];
                    String updCat = words[2];
                    int updQty = Integer.parseInt(words[3]);
                    double updPr = Double.parseDouble(words[4]);

                    productService.update(new Product(updId, updName, updCat, updQty, updPr));
                    return "Product updated";

                case MessagePOJO.DELETE_PRODUCT:
                    int delId = Integer.parseInt(words[0]);
                    boolean deleted = productService.deleteById(delId);
                    return deleted ? "Product deleted" : "Product not found";

                case MessagePOJO.SEARCH_PRODUCTS:
                    ProductFilter filter = new ProductFilter();

                    for (String param : words) {
                        String[] keyValue = param.split("=");
                        if (keyValue.length == 2) {
                            String key = keyValue[0];
                            String value = keyValue[1];

                            if (key.equals("name")) {
                                filter.setName(value);
                            }
                            else if (key.equals("category")) {
                                filter.setCategory(value);
                            }
                            else if (key.equals("minPrice")) {
                                filter.setMinPrice(Double.parseDouble(value));
                            }
                            else if (key.equals("maxPrice")) {
                                filter.setMaxPrice(Double.parseDouble(value));
                            }
                            else if (key.equals("minQuantity")) {
                                filter.setMinQuantity(Integer.parseInt(value));
                            }
                            else if (key.equals("maxQuantity")){
                                filter.setMaxQuantity(Integer.parseInt(value));
                            }
                            else if (key.equals("page")){
                                filter.setPage(Integer.parseInt(value));
                            }
                            else if (key.equals("pageSize")){
                                filter.setPageSize(Integer.parseInt(value));
                            }
                        }
                    }

                    PageResult<Product> result = productService.search(filter);
                    if (result.getItems().isEmpty()) return "Nothing found matching your criteria";

                    return "Page " + result.getCurrentPage() + " of " + result.getTotalPages() + ":\n" +
                            buildProductList(result.getItems());

                default:
                    return "Unknown command: " + commandType;
            }

        } catch (IllegalArgumentException e) {
            return "Error: " + e.getMessage();
        } catch (Exception e) {
            return "Bad request format: " + e.getMessage();
        }
    }

    private String buildProductList(List<Product> products) {
        StringBuilder sb = new StringBuilder();
        for (Product p : products) {
            sb.append(p.toString()).append("\n");
        }
        return sb.toString().trim();
    }
}