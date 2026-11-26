package sbsd.webshop.product_service.category;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class CategorySeeder implements CommandLineRunner {

    private final CategoryRepository categories;

    public CategorySeeder(CategoryRepository categories) {
        this.categories = categories;
    }

    @Override
    public void run(String... args) {
        seed("Electronics", "Gadgets, devices, and accessories", true);
        seed("Clothing", "Apparel for all occasions", true);
        seed("Food & Beverage", "Edible and drinkable items, including unicorn meat", true);
        seed("Books", "Printed and digital reading material", true);
    }

    private void seed(String name, String description, boolean active) {
        if (categories.existsByName(name)) return;
        Category c = new Category();
        c.setName(name);
        c.setDescription(description);
        c.setActive(active);
        categories.save(c);
    }
}
