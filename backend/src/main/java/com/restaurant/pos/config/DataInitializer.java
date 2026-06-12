package com.restaurant.pos.config;

import com.restaurant.pos.model.*;
import com.restaurant.pos.model.enums.TableStatus;
import com.restaurant.pos.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CategoryRepository categoryRepository;
    private final MenuItemRepository menuItemRepository;
    private final RestaurantTableRepository tableRepository;
    private final PasswordEncoder passwordEncoder;
    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final BranchRepository branchRepository;
    private final IngredientRepository ingredientRepository;
    private final RecipeItemRepository recipeItemRepository;
    private final ShiftRepository shiftRepository;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute("ALTER TABLE restaurant_tables DROP INDEX UK_1t9vy8tg8eidmfw4k887ibeu1");
            log.info("Dropped old unique index UK_1t9vy8tg8eidmfw4k887ibeu1 from restaurant_tables");
        } catch (Exception e) {
            log.debug("Could not drop index UK_1t9vy8tg8eidmfw4k887ibeu1 (may not exist): {}", e.getMessage());
        }

        if (branchRepository.count() > 0) {
            log.info("Database already seeded with branches. Checking for users without branch associations...");
            Branch defaultBranch = branchRepository.findAll().stream().findFirst().orElse(null);
            if (defaultBranch != null) {
                userRepository.findAll().forEach(u -> {
                    if (u.getBranch() == null) {
                        log.info("Assigning user {} to default branch {}", u.getUsername(), defaultBranch.getName());
                        u.setBranch(defaultBranch);
                        userRepository.save(u);
                    }
                });
            }
            log.info("Database already seeded with branches, skipping initialization.");
            return;
        }

        log.info("Seeding database with updated PKR initial data and enterprise entities...");

        // Drop existing data to avoid PK/FK conflicts and allow fresh Rs. reseed
        paymentRepository.deleteAll();
        invoiceRepository.deleteAll();
        orderItemRepository.deleteAll();
        orderRepository.deleteAll();
        shiftRepository.deleteAll();
        tableRepository.deleteAll();
        menuItemRepository.deleteAll();
        categoryRepository.deleteAll();
        customerRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
        recipeItemRepository.deleteAll();
        ingredientRepository.deleteAll();
        branchRepository.deleteAll();

        // ── Branches ──
        Branch mainBranch = branchRepository.save(Branch.builder()
                .name("Flavour Haven Headquarters")
                .address("Plot 12-C, Khayaban-e-Ittehad, DHA Phase 6, Karachi")
                .phone("+92 21 3555 1001")
                .build());

        Branch CliftonBranch = branchRepository.save(Branch.builder()
                .name("Flavour Haven Clifton")
                .address("Block 4, Clifton, near BBQ Tonight, Karachi")
                .phone("+92 21 3555 1002")
                .build());

        // ── Ingredients ──
        Ingredient basmatiRice = ingredientRepository.save(Ingredient.builder().name("Basmati Rice").stockQuantity(new BigDecimal("100.0")).unit("kg").minStockLevel(new BigDecimal("20.0")).branch(mainBranch).build());
        Ingredient chicken = ingredientRepository.save(Ingredient.builder().name("Chicken Breast").stockQuantity(new BigDecimal("150.0")).unit("kg").minStockLevel(new BigDecimal("30.0")).branch(mainBranch).build());
        Ingredient beefPatty = ingredientRepository.save(Ingredient.builder().name("Beef Patty").stockQuantity(new BigDecimal("200.0")).unit("pcs").minStockLevel(new BigDecimal("50.0")).branch(mainBranch).build());
        Ingredient cheeseSlice = ingredientRepository.save(Ingredient.builder().name("Cheese Slice").stockQuantity(new BigDecimal("300.0")).unit("pcs").minStockLevel(new BigDecimal("60.0")).branch(mainBranch).build());
        Ingredient burgerBun = ingredientRepository.save(Ingredient.builder().name("Burger Bun").stockQuantity(new BigDecimal("200.0")).unit("pcs").minStockLevel(new BigDecimal("40.0")).branch(mainBranch).build());
        Ingredient potatoes = ingredientRepository.save(Ingredient.builder().name("Potatoes").stockQuantity(new BigDecimal("80.0")).unit("kg").minStockLevel(new BigDecimal("15.0")).branch(mainBranch).build());
        Ingredient mintLeaves = ingredientRepository.save(Ingredient.builder().name("Mint Leaves").stockQuantity(new BigDecimal("10.0")).unit("kg").minStockLevel(new BigDecimal("2.0")).branch(mainBranch).build());
        Ingredient sodaSyrup = ingredientRepository.save(Ingredient.builder().name("Soda Syrup").stockQuantity(new BigDecimal("50.0")).unit("liters").minStockLevel(new BigDecimal("10.0")).branch(mainBranch).build());

        // Seed some ingredients for Clifton as well
        ingredientRepository.save(Ingredient.builder().name("Basmati Rice").stockQuantity(new BigDecimal("50.0")).unit("kg").minStockLevel(new BigDecimal("10.0")).branch(CliftonBranch).build());
        ingredientRepository.save(Ingredient.builder().name("Chicken Breast").stockQuantity(new BigDecimal("80.0")).unit("kg").minStockLevel(new BigDecimal("15.0")).branch(CliftonBranch).build());

        // ── Roles ──
        Role admin = roleRepository.save(Role.builder().name("ADMIN").description("System Administrator").build());
        Role manager = roleRepository.save(Role.builder().name("MANAGER").description("Restaurant Manager").build());
        Role cashier = roleRepository.save(Role.builder().name("CASHIER").description("Cashier Staff").build());
        Role waiter = roleRepository.save(Role.builder().name("WAITER").description("Waiter Staff").build());
        Role kitchen = roleRepository.save(Role.builder().name("KITCHEN_STAFF").description("Kitchen Staff").build());
        Role customerRole = roleRepository.save(Role.builder().name("CUSTOMER").description("Customer").build());

        // ── Staff Users ──
        userRepository.save(User.builder().username("admin").password(passwordEncoder.encode("admin123"))
                .fullName("System Admin").email("admin@flavourhaven.com").phone("555-0001").role(admin).enabled(true).branch(mainBranch).build());
        userRepository.save(User.builder().username("manager").password(passwordEncoder.encode("manager123"))
                .fullName("John Manager").email("manager@flavourhaven.com").phone("555-0002").role(manager).enabled(true).branch(mainBranch).build());
        userRepository.save(User.builder().username("cashier").password(passwordEncoder.encode("cashier123"))
                .fullName("Sarah Cashier").email("cashier@flavourhaven.com").phone("555-0003").role(cashier).enabled(true).branch(mainBranch).build());
        userRepository.save(User.builder().username("waiter").password(passwordEncoder.encode("waiter123"))
                .fullName("Mike Waiter").email("waiter@flavourhaven.com").phone("555-0004").role(waiter).enabled(true).branch(mainBranch).build());
        userRepository.save(User.builder().username("kitchen").password(passwordEncoder.encode("kitchen123"))
                .fullName("Chef Antonio").email("kitchen@flavourhaven.com").phone("555-0005").role(kitchen).enabled(true).branch(mainBranch).build());

        // Clifton cashier
        userRepository.save(User.builder().username("cashier2").password(passwordEncoder.encode("cashier123"))
                .fullName("Sarah Clifton").email("cliftoncashier@flavourhaven.com").phone("555-0006").role(cashier).enabled(true).branch(CliftonBranch).build());

        // ── Sample Customer ──
        User custUser = userRepository.save(User.builder().username("customer").password(passwordEncoder.encode("customer123"))
                .fullName("Jane Customer").email("customer@email.com").phone("555-1001").role(customerRole).enabled(true).branch(mainBranch).build());
        customerRepository.save(Customer.builder().user(custUser).address("123 Main St").loyaltyPoints(0).build());

        // ── Categories ──
        Category appetizers = categoryRepository.save(Category.builder().name("Appetizers").displayOrder(1).description("Start your meal right").iconClass("fa-utensils").build());
        Category fastFood = categoryRepository.save(Category.builder().name("Fast Food").displayOrder(2).description("Burgers, fries, and quick bites").iconClass("fa-hamburger").build());
        Category mainCourse = categoryRepository.save(Category.builder().name("Main Course").displayOrder(3).description("Hearty main dishes").iconClass("fa-drumstick-bite").build());
        Category pizza = categoryRepository.save(Category.builder().name("Pizza").displayOrder(4).description("Wood-fired pizzas").iconClass("fa-pizza-slice").build());
        Category pasta = categoryRepository.save(Category.builder().name("Pasta").displayOrder(5).description("Fresh Italian pasta").iconClass("fa-bowl-food").build());
        Category drinks = categoryRepository.save(Category.builder().name("Drinks").displayOrder(6).description("Refreshing beverages").iconClass("fa-glass-water").build());
        Category desserts = categoryRepository.save(Category.builder().name("Desserts").displayOrder(7).description("Sweet endings").iconClass("fa-ice-cream").build());

        // ── Menu Items & Recipes ──
        // Appetizers
        addItem("Bruschetta", "Toasted bread topped with fresh tomatoes, basil, and mozzarella", "450.00", appetizers, "https://images.unsplash.com/photo-1572695157366-5e585ab2b69f?w=400&h=300&fit=crop", mainBranch);
        addItem("Garlic Bread", "Crispy bread with garlic butter and fresh herbs", "350.00", appetizers, "https://images.unsplash.com/photo-1619535860434-ba1d8fa12536?w=400&h=300&fit=crop", mainBranch);
        addItem("Caesar Salad", "Romaine lettuce, croutons, parmesan with caesar dressing", "550.00", appetizers, "https://images.unsplash.com/photo-1546793665-c74683f339c1?w=400&h=300&fit=crop", mainBranch);
        addItem("Soup of the Day", "Chef's daily selection served with artisan bread", "400.00", appetizers, "https://images.unsplash.com/photo-1547592166-23ac45744acd?w=400&h=300&fit=crop", mainBranch);

        // Fast Food
        MenuItem zinger = addItem("Zinger Burger", "Crispy fried chicken fillet with lettuce and mayo in toasted bun", "550.00", fastFood, "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=400&h=300&fit=crop", mainBranch);
        recipeItemRepository.save(RecipeItem.builder().menuItem(zinger).ingredient(chicken).quantityRequired(new BigDecimal("0.200")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(zinger).ingredient(burgerBun).quantityRequired(new BigDecimal("1.000")).build());

        MenuItem smashBurger = addItem("Beef Smash Burger", "Double smashed beef patties, cheddar cheese, special sauce", "650.00", fastFood, "https://images.unsplash.com/photo-1550547660-d9450f859349?w=400&h=300&fit=crop", mainBranch);
        recipeItemRepository.save(RecipeItem.builder().menuItem(smashBurger).ingredient(beefPatty).quantityRequired(new BigDecimal("2.000")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(smashBurger).ingredient(cheeseSlice).quantityRequired(new BigDecimal("2.000")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(smashBurger).ingredient(burgerBun).quantityRequired(new BigDecimal("1.000")).build());

        addItem("Club Sandwich", "Classic double-decker sandwich with chicken, egg, cheese, and veggies", "480.00", fastFood, "https://images.unsplash.com/photo-1528735602780-2552fd46c7af?w=400&h=300&fit=crop", mainBranch);
        
        MenuItem fries = addItem("Loaded Fries", "Crispy french fries topped with melted cheese, jalapenos, and garlic mayo", "280.00", fastFood, "https://images.unsplash.com/photo-1573080496219-bb080dd4f877?w=400&h=300&fit=crop", mainBranch);
        recipeItemRepository.save(RecipeItem.builder().menuItem(fries).ingredient(potatoes).quantityRequired(new BigDecimal("0.300")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(fries).ingredient(cheeseSlice).quantityRequired(new BigDecimal("1.000")).build());

        // Main Course
        addItem("Grilled Salmon", "Atlantic salmon with lemon butter sauce, seasonal vegetables", "1800.00", mainCourse, "https://images.unsplash.com/photo-1467003909585-2f8a72700288?w=400&h=300&fit=crop", mainBranch);
        addItem("Beef Steak", "8oz premium beef steak with mushroom sauce and fries", "2200.00", mainCourse, "https://images.unsplash.com/photo-1600891964092-4316c288032e?w=400&h=300&fit=crop", mainBranch);
        addItem("Chicken Parmesan", "Breaded chicken breast with marinara and melted cheese", "1200.00", mainCourse, "https://images.unsplash.com/photo-1632778149955-e80f8ceca2e8?w=400&h=300&fit=crop", mainBranch);
        addItem("Lamb Chops", "Herb-crusted lamb chops with mint sauce and roasted potatoes", "2500.00", mainCourse, "https://images.unsplash.com/photo-1514516345957-556ca7d90a29?w=400&h=300&fit=crop", mainBranch);
        
        MenuItem biryani = addItem("Chicken Biryani", "Fragrant basmati rice layered with spiced chicken and herbs", "450.00", mainCourse, "https://images.unsplash.com/photo-1633945274405-b6c8069047b0?w=400&h=300&fit=crop", mainBranch);
        recipeItemRepository.save(RecipeItem.builder().menuItem(biryani).ingredient(basmatiRice).quantityRequired(new BigDecimal("0.250")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(biryani).ingredient(chicken).quantityRequired(new BigDecimal("0.300")).build());

        addItem("Chicken Karahi", "Traditional stir-fried chicken in tomato and ginger gravy", "1200.00", mainCourse, "https://images.unsplash.com/photo-1606491956689-2ea866880c84?w=400&h=300&fit=crop", mainBranch);

        // Pizza
        addItem("Margherita Pizza", "Fresh mozzarella, tomato sauce, basil on thin crust", "1100.00", pizza, "https://images.unsplash.com/photo-1574071318508-1cdbab80d002?w=400&h=300&fit=crop", mainBranch);
        addItem("Pepperoni Pizza", "Classic pepperoni with mozzarella cheese", "1300.00", pizza, "https://images.unsplash.com/photo-1628840042765-356cda07504e?w=400&h=300&fit=crop", mainBranch);
        addItem("BBQ Chicken Pizza", "Grilled chicken, BBQ sauce, red onion, cilantro", "1400.00", pizza, "https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=400&h=300&fit=crop", mainBranch);
        addItem("Chicken Fajita Pizza", "Spiced fajita chicken, bell peppers, onions, mozzarella", "1250.00", pizza, "https://images.unsplash.com/photo-1513104890138-7c749659a591?w=400&h=300&fit=crop", mainBranch);

        // Pasta
        addItem("Spaghetti Carbonara", "Classic Roman pasta with egg, pecorino, and guanciale", "950.00", pasta, "https://images.unsplash.com/photo-1612874742237-6526221588e3?w=400&h=300&fit=crop", mainBranch);
        addItem("Fettuccine Alfredo", "Creamy parmesan sauce over fresh fettuccine", "1050.00", pasta, "https://images.unsplash.com/photo-1645112411341-6c4fd023714a?w=400&h=300&fit=crop", mainBranch);
        addItem("Penne Arrabbiata", "Spicy tomato sauce with garlic and red chili flakes", "850.00", pasta, "https://images.unsplash.com/photo-1563379926898-05f4575a45d8?w=400&h=300&fit=crop", mainBranch);
        addItem("Chicken Lasagna", "Layers of pasta with minced chicken, cheese, and bechamel sauce", "950.00", pasta, "https://images.unsplash.com/photo-1619895092538-128341789043?w=400&h=300&fit=crop", mainBranch);

        // Drinks
        addItem("Fresh Orange Juice", "Freshly squeezed orange juice", "250.00", drinks, "https://images.unsplash.com/photo-1621506289937-a8e4df240d0b?w=400&h=300&fit=crop", mainBranch);
        addItem("Iced Coffee", "Cold brew coffee with cream", "350.00", drinks, "https://images.unsplash.com/photo-1461023058943-07fcbe16d735?w=400&h=300&fit=crop", mainBranch);
        addItem("Sparkling Water", "San Pellegrino sparkling mineral water", "180.00", drinks, "https://images.unsplash.com/photo-1523362628745-0c100150b504?w=400&h=300&fit=crop", mainBranch);
        addItem("Mango Smoothie", "Fresh mango blended with yogurt and ice", "450.00", drinks, "https://images.unsplash.com/photo-1546173159-315724a31696?w=400&h=300&fit=crop", mainBranch);
        
        MenuItem margarita = addItem("Mint Margarita", "Refreshing blend of mint, lime, and soda", "280.00", drinks, "https://images.unsplash.com/photo-1513558161293-cdaf765ed2fd?w=400&h=300&fit=crop", mainBranch);
        recipeItemRepository.save(RecipeItem.builder().menuItem(margarita).ingredient(mintLeaves).quantityRequired(new BigDecimal("0.050")).build());
        recipeItemRepository.save(RecipeItem.builder().menuItem(margarita).ingredient(sodaSyrup).quantityRequired(new BigDecimal("0.200")).build());

        addItem("Piña Colada", "Pineapple juice and coconut cream blended with ice", "350.00", drinks, "https://images.unsplash.com/photo-1545696913-b39cd8523f36?w=400&h=300&fit=crop", mainBranch);
        addItem("Peach Iced Tea", "Chilled black tea infused with sweet peach flavor", "280.00", drinks, "https://images.unsplash.com/photo-1556679343-c7306c1976bc?w=400&h=300&fit=crop", mainBranch);

        // Desserts
        addItem("Tiramisu", "Classic Italian coffee-flavored layered dessert", "650.00", desserts, "https://images.unsplash.com/photo-1571877227200-a0d98ea607e9?w=400&h=300&fit=crop", mainBranch);
        addItem("Chocolate Lava Cake", "Warm chocolate cake with molten center, vanilla ice cream", "750.00", desserts, "https://images.unsplash.com/photo-1624353365286-3f8d62daad51?w=400&h=300&fit=crop", mainBranch);
        addItem("Cheesecake", "New York style cheesecake with berry compote", "800.00", desserts, "https://images.unsplash.com/photo-1508737027454-e6454ef45afd?w=400&h=300&fit=crop", mainBranch);
        addItem("Gelato", "Three scoops of authentic Italian gelato", "450.00", desserts, "https://images.unsplash.com/photo-1557142046-c704a3adf364?w=400&h=300&fit=crop", mainBranch);

        // ── Restaurant Tables ──
        for (int i = 1; i <= 15; i++) {
            int capacity = (i <= 5) ? 2 : (i <= 10) ? 4 : (i <= 13) ? 6 : 8;
            String zone = (i <= 5) ? "Window" : (i <= 10) ? "Main" : (i <= 13) ? "Terrace" : "VIP";
            tableRepository.save(RestaurantTable.builder()
                    .tableNumber(i).capacity(capacity)
                    .status(TableStatus.AVAILABLE).zone(zone).branch(mainBranch).build());
        }

        // Clifton tables
        for (int i = 1; i <= 5; i++) {
            tableRepository.save(RestaurantTable.builder()
                    .tableNumber(i).capacity(4)
                    .status(TableStatus.AVAILABLE).zone("Main").branch(CliftonBranch).build());
        }

        log.info("Database seeding complete! Default credentials:");
        log.info("  Admin:    admin / admin123");
        log.info("  Manager:  manager / manager123");
        log.info("  Cashier:  cashier / cashier123");
        log.info("  Waiter:   waiter / waiter123");
        log.info("  Kitchen:  kitchen / kitchen123");
        log.info("  Customer: customer / customer123");
    }

    private MenuItem addItem(String name, String desc, String price, Category cat, String img, Branch branch) {
        String station = "KITCHEN";
        if ("Drinks".equalsIgnoreCase(cat.getName())) {
            station = "BEVERAGES";
        } else if ("Desserts".equalsIgnoreCase(cat.getName())) {
            station = "DESSERTS";
        } else if ("Fast Food".equalsIgnoreCase(cat.getName())) {
            station = "FRYER";
        } else if ("Pizza".equalsIgnoreCase(cat.getName())) {
            station = "OVEN";
        }

        return menuItemRepository.save(MenuItem.builder()
                .name(name).description(desc).price(new BigDecimal(price))
                .category(cat).imageUrl(img).available(true)
                .station(station).branch(branch).build());
    }
}
