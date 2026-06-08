package message.net.service;

import java.util.List;

public class PageResult<T> {
    private List<T> items;
    private int totalItems;
    private int totalPages;
    private int currentPage;

    public PageResult(List<T> items, int totalItems, int totalPages, int currentPage) {
        this.items = items;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
        this.currentPage = currentPage;
    }

    public List<T> getItems() { return items; }
    public int getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }
    public int getCurrentPage() { return currentPage; }
}