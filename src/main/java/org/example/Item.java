
package org.example;

import java.time.LocalDate;

public class Item {

    private int userId;
    private String itemName;
    private int categoryId;
    private String description;
    private String location;
    private String itemType;
    private LocalDate itemDate;

    public Item(int userId, String itemName, int categoryId,
                String description, String location,
                String itemType, LocalDate itemDate) {

        this.userId = userId;
        this.itemName = itemName;
        this.categoryId = categoryId;
        this.description = description;
        this.location = location;
        this.itemType = itemType;
        this.itemDate = itemDate;
    }

    public int getUserId() {
        return userId;
    }

    public String getItemName() {
        return itemName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public String getItemType() {
        return itemType;
    }

    public LocalDate getItemDate() {
        return itemDate;
    }
}
