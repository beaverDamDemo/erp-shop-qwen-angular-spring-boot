package com.portfolio.erpqwen.computerpartsshop.seed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Generates a year of shop history by simulating it day by day: initial stock-up,
 * supplier deliveries, in-house assembly of pre-built PCs and customer sales.
 * All timestamps are backdated relative to "now", so the newest data is from today.
 * Stock on hand at the end equals the sum of all stock movements.
 *
 * The random seed is fixed: catalog, suppliers and customers are identical on every
 * run; the sales history follows the calendar of the seeding date.
 */
final class DemoDataGenerator {

    static final int DAYS = 365;
    static final BigDecimal VAT_DIVISOR = new BigDecimal("1.20");
    private static final long SEED = 20261219L;

    // ------------------------------------------------------------------ output model

    record CategoryRow(long id, String code, String name) {
    }

    record SupplierRow(long id, String name, String contact, String email, String phone, String city, String country, OffsetDateTime createdAt) {
    }

    record CustomerRow(long id, String number, String type, String name, String contact, String email, String phone,
                       String city, String country, String vatNumber, OffsetDateTime createdAt) {
    }

    static final class ProductRow {
        long id;
        String sku;
        String name;
        String brand;
        long categoryId;
        String categoryCode;
        Long supplierId;
        String description;
        BigDecimal price;
        int stock;
        int reorderLevel;
        int target;
        boolean prebuilt;
        Map<String, Object> attrs;
        OffsetDateTime createdAt;
        double weight;
    }

    record BomRow(long prebuiltId, long componentId, int quantity) {
    }

    record InvoiceRow(long id, String number, long customerId, LocalDate date, String status, String payment,
                      BigDecimal net, BigDecimal vat, BigDecimal gross, String createdBy, OffsetDateTime createdAt) {
    }

    record InvoiceLineRow(long id, long invoiceId, int lineNo, long productId, int quantity, BigDecimal unitPrice,
                          BigDecimal discountPct, BigDecimal lineTotal) {
    }

    record DeliveryRow(long id, String number, long supplierId, LocalDate date, String supplierRef, String receivedBy, OffsetDateTime createdAt) {
    }

    record DeliveryLineRow(long id, long deliveryId, int lineNo, long productId, int quantity, BigDecimal unitCost) {
    }

    record MovementRow(long id, long productId, String type, int quantity, int stockAfter, String refType, Long refId,
                       String note, OffsetDateTime movedAt) {
    }

    final List<CategoryRow> categories = new ArrayList<>();
    final List<SupplierRow> suppliers = new ArrayList<>();
    final List<CustomerRow> customers = new ArrayList<>();
    final List<ProductRow> products = new ArrayList<>();
    final List<BomRow> bom = new ArrayList<>();
    final List<InvoiceRow> invoices = new ArrayList<>();
    final List<InvoiceLineRow> invoiceLines = new ArrayList<>();
    final List<DeliveryRow> deliveries = new ArrayList<>();
    final List<DeliveryLineRow> deliveryLines = new ArrayList<>();
    final List<MovementRow> movements = new ArrayList<>();

    // ------------------------------------------------------------------ state

    private final Random rnd = new Random(SEED);
    private final ZoneId zone;
    private final ZonedDateTime now;
    private final LocalDate today;
    private final LocalDate firstDay;

    private final Map<String, ProductRow> productsByName = new HashMap<>();
    private final Map<String, List<ProductRow>> productsByCategory = new LinkedHashMap<>();
    private final Map<Long, List<BomRow>> bomByPrebuilt = new HashMap<>();
    private final int[] customerCreatedDay;
    private final Map<Integer, Integer> invoiceSeqByYear = new HashMap<>();
    private final Map<Integer, Integer> deliverySeqByYear = new HashMap<>();
    private long invoiceLineId;
    private long deliveryLineId;
    private long movementId;
    private double[] cumulativeWeight;
    private ProductRow[] sellable;

    /** Sales that must exist so the assistant's example questions have an answer. */
    private record PlantedSale(int day, int customerIndex, LocalTime time, List<Prebuilts.Part> items) {
    }

    private final List<PlantedSale> planted = new ArrayList<>();

    DemoDataGenerator(ZonedDateTime now) {
        this.now = now;
        this.zone = now.getZone();
        this.today = now.toLocalDate();
        this.firstDay = today.minusDays(DAYS - 1);
        this.customerCreatedDay = new int[150];
    }

    DemoDataGenerator generate() {
        buildCategoriesAndSuppliers();
        buildProducts();
        buildPrebuilts();
        buildCustomers();
        planStories();
        prepareDemand();
        simulate();
        return this;
    }

    // ------------------------------------------------------------------ master data

    private void buildCategoriesAndSuppliers() {
        long id = 1;
        for (Catalog.Category c : Catalog.CATEGORIES) {
            categories.add(new CategoryRow(id++, c.code(), c.name()));
        }
        id = 1;
        for (Catalog.SupplierInfo s : Catalog.SUPPLIERS) {
            String email = "orders@" + s.emailDomain();
            suppliers.add(new SupplierRow(id++, s.name(), s.contact(), email, s.phone(), s.city(), s.country(), at(0, 8, 0)));
        }
    }

    private void buildProducts() {
        Map<String, Integer> seqByCategory = new HashMap<>();
        Map<String, Catalog.Category> catByCode = new HashMap<>();
        Catalog.CATEGORIES.forEach(c -> catByCode.put(c.code(), c));
        for (Catalog.Item item : Catalog.build()) {
            Catalog.Category cat = catByCode.get(item.category());
            ProductRow p = newProduct(item.category(), item.brand(), item.name(), round2(roundRetail(item.price())), item.attrs(), seqByCategory);
            p.supplierId = (long) cat.supplier();
            double r = rnd.nextDouble();
            double priceFactor = clamp(Math.sqrt(60.0 / p.price.doubleValue()), 0.35, 2.5);
            p.weight = cat.demand() * (0.12 + Math.pow(r, 2.5) * 2.2) * priceFactor;
            if (productsByName.put(p.name, p) != null) {
                throw new IllegalStateException("Duplicate product name in catalog: " + p.name);
            }
        }
    }

    private void buildPrebuilts() {
        Map<String, Integer> seq = new HashMap<>();
        seq.put("PREBUILT", 0);
        for (Prebuilts.Prebuilt pc : Prebuilts.ALL) {
            double cost = 0;
            String cpu = null;
            String gpu = null;
            int ramGb = 0;
            List<String> storage = new ArrayList<>();
            List<ProductRow> parts = new ArrayList<>();
            for (Prebuilts.Part part : pc.parts()) {
                ProductRow c = productsByName.get(part.productName());
                if (c == null) {
                    throw new IllegalStateException("Pre-built " + pc.name() + " uses unknown product: " + part.productName());
                }
                parts.add(c);
                cost += c.price.doubleValue() * part.quantity();
                switch (c.categoryCode) {
                    case "CPU" -> cpu = c.name.replace(" Processor (Box)", "");
                    case "GPU" -> gpu = (String) c.attrs.get("chipset") + " " + c.attrs.get("memory_gb") + "GB";
                    case "RAM" -> ramGb += (Integer) c.attrs.get("capacity_gb");
                    case "SSD", "HDD" -> {
                        int gb = (Integer) c.attrs.get("capacity_gb");
                        storage.add((gb >= 1000 ? gb / 1000 + " TB" : gb + " GB") + ("SSD".equals(c.categoryCode) ? " SSD" : " HDD"));
                    }
                    default -> {
                    }
                }
            }
            double price = Math.floor((cost * 1.06 + 99) / 10) * 10 + 9;
            Map<String, Object> attrs = Prebuilts.attributes(pc, cpu, gpu, ramGb, String.join(" + ", storage));
            ProductRow p = newProduct("PREBUILT", "Mythic Chipworks", pc.name(), round2(price), attrs, seq);
            p.prebuilt = true;
            p.supplierId = null;
            p.description = "Assembled and tested in-house by Mythic Chipworks. Parts: "
                    + String.join("; ", pc.parts().stream().map(x -> (x.quantity() > 1 ? x.quantity() + "x " : "") + x.productName()).toList()) + ".";
            p.weight = 1.2 * (0.6 + rnd.nextDouble()) * clamp(Math.sqrt(1500.0 / price), 0.5, 1.6);
            productsByName.put(p.name, p);
            List<BomRow> rows = new ArrayList<>();
            for (int i = 0; i < parts.size(); i++) {
                BomRow b = new BomRow(p.id, parts.get(i).id, pc.parts().get(i).quantity());
                bom.add(b);
                rows.add(b);
            }
            bomByPrebuilt.put(p.id, rows);
        }
    }

    private ProductRow newProduct(String cat, String brand, String name, BigDecimal price, Map<String, Object> attrs,
                                  Map<String, Integer> seqByCategory) {
        ProductRow p = new ProductRow();
        p.id = products.size() + 1L;
        int seq = seqByCategory.merge(cat, 1, Integer::sum);
        p.sku = "MC-" + cat + "-" + String.format("%04d", seq);
        p.name = name;
        p.brand = brand;
        p.categoryCode = cat;
        p.categoryId = categories.stream().filter(c -> c.code().equals(cat)).findFirst().orElseThrow().id();
        p.price = price;
        p.attrs = attrs;
        p.createdAt = at(0, 7, 30);
        products.add(p);
        productsByCategory.computeIfAbsent(cat, k -> new ArrayList<>()).add(p);
        return p;
    }

    private static final String[] FIRST = {"Liam", "Emma", "Noah", "Olivia", "Lucas", "Mia", "Mateo", "Sofia", "Elias", "Hannah",
            "Jonas", "Lea", "Felix", "Clara", "Oscar", "Freya", "Hugo", "Alice", "Leo", "Nora", "Adam", "Ella", "Viktor", "Zoe",
            "Daniel", "Amira", "Tomasz", "Kasia", "Marco", "Giulia", "Pablo", "Lucia", "Ahmed", "Yasmin", "Kenji", "Aiko", "Ravi",
            "Priya", "Chen", "Mei", "Erik", "Ingrid", "Sven", "Astrid", "Mikko", "Aino", "Jan", "Petra", "Luka", "Ana", "Omar",
            "Leila", "Samuel", "Grace", "Nikolai", "Irina", "Diego", "Valentina", "Jakob", "Maja"};
    private static final String[] LAST = {"Novak", "Schmidt", "Rossi", "Garcia", "Kowalski", "Jansen", "Dubois", "Lindqvist",
            "Horvat", "Petrov", "Müller", "Bianchi", "Fernandez", "Nowak", "de Vries", "Laurent", "Andersson", "Kovač", "Ivanova",
            "Weber", "Ricci", "Lopez", "Wiśniewski", "Bakker", "Moreau", "Nilsson", "Varga", "Popescu", "Fischer", "Costa",
            "Martins", "Svoboda", "Dvořák", "Kaya", "Yilmaz", "Tanaka", "Sato", "Kim", "Park", "Singh", "Patel", "Wang", "Li",
            "O'Brien", "Murphy", "Hughes", "Virtanen", "Korhonen", "Hansen", "Berg"};
    private static final String[][] CITIES = {{"Vienna", "Austria", "AT"}, {"Graz", "Austria", "AT"}, {"Berlin", "Germany", "DE"},
            {"Munich", "Germany", "DE"}, {"Hamburg", "Germany", "DE"}, {"Prague", "Czech Republic", "CZ"}, {"Brno", "Czech Republic", "CZ"},
            {"Bratislava", "Slovakia", "SK"}, {"Budapest", "Hungary", "HU"}, {"Ljubljana", "Slovenia", "SI"}, {"Zagreb", "Croatia", "HR"},
            {"Warsaw", "Poland", "PL"}, {"Kraków", "Poland", "PL"}, {"Amsterdam", "Netherlands", "NL"}, {"Rotterdam", "Netherlands", "NL"},
            {"Brussels", "Belgium", "BE"}, {"Paris", "France", "FR"}, {"Lyon", "France", "FR"}, {"Milan", "Italy", "IT"},
            {"Madrid", "Spain", "ES"}, {"Lisbon", "Portugal", "PT"}, {"Copenhagen", "Denmark", "DK"}, {"Stockholm", "Sweden", "SE"},
            {"Helsinki", "Finland", "FI"}, {"Dublin", "Ireland", "IE"}};
    private static final String[] BIZ_A = {"Kestrel", "Bluepeak", "Ironleaf", "Northgate", "Brightwater", "Copperline", "Silverfox",
            "Redwood", "Lumen", "Granite", "Harbor", "Quillstone", "Falcon Ridge", "Meadowlark", "Oakmont", "Stormcloud", "Pinecrest",
            "Amberfield", "Cobalt", "Driftwood"};
    private static final String[] BIZ_B = {"Forge Studios", "Labs", "Media", "Engineering", "Design Studio", "Architects", "Analytics",
            "Esports Club", "Accounting", "Consulting", "Games", "Logistics", "Dental Clinic", "Law Office", "Software", "Animation",
            "Print & Copy", "Robotics", "School of Music", "Photography"};
    private static final String[] BIZ_SUFFIX = {"GmbH", "s.r.o.", "B.V.", "Ltd", "S.A.", "AB", "Oy", "Sp. z o.o.", "SRL", "ApS"};

    private void buildCustomers() {
        int n = customerCreatedDay.length;
        int businesses = 40;
        java.util.Set<String> usedNames = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) {
            boolean business = i < businesses;
            String[] city = CITIES[rnd.nextInt(CITIES.length)];
            String first = FIRST[rnd.nextInt(FIRST.length)];
            String last = LAST[rnd.nextInt(LAST.length)];
            String person = first + " " + last;
            int createdDay = rnd.nextDouble() < 0.35 ? rnd.nextInt(3) : 3 + rnd.nextInt(DAYS - 10);
            customerCreatedDay[i] = createdDay;
            String name;
            String email;
            String vat = null;
            String contact = null;
            if (business) {
                do {
                    name = i == 0 ? "Kestrel Forge Studios GmbH"
                            : BIZ_A[rnd.nextInt(BIZ_A.length)] + " " + BIZ_B[rnd.nextInt(BIZ_B.length)] + " " + BIZ_SUFFIX[rnd.nextInt(BIZ_SUFFIX.length)];
                } while (!usedNames.add(name));
                contact = person;
                String slug = name.replaceAll("\\b(GmbH|s\\.r\\.o\\.|B\\.V\\.|Ltd|S\\.A\\.|AB|Oy|Sp\\. z o\\.o\\.|SRL|ApS)$", "")
                        .trim().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
                email = "office@" + slug + ".example";
                vat = city[2] + (100000000 + rnd.nextInt(899999999));
            } else {
                name = person;
                email = ascii(first.toLowerCase()) + "." + ascii(last.toLowerCase()).replaceAll("[^a-z]", "") + (rnd.nextInt(90) + 10) + "@mail.example";
            }
            String phone = phonePrefix(city[2]) + " " + (100 + rnd.nextInt(900)) + " " + (1000 + rnd.nextInt(9000));
            customers.add(new CustomerRow(i + 1L, "C-" + (10001 + i), business ? "BUSINESS" : "INDIVIDUAL", name, contact,
                    email, phone, city[0], city[1], vat, at(createdDay, 8, rnd.nextInt(60))));
        }
        // the planted customers below must exist before their purchases
        customerCreatedDay[0] = 20;
        customers.set(0, withCreated(customers.get(0), 20));
        customerCreatedDay[60] = Math.min(customerCreatedDay[60], DAYS - 40);
        customers.set(60, withCreated(customers.get(60), customerCreatedDay[60]));
    }

    private CustomerRow withCreated(CustomerRow c, int day) {
        return new CustomerRow(c.id(), c.number(), c.type(), c.name(), c.contact(), c.email(), c.phone(), c.city(), c.country(),
                c.vatNumber(), at(day, 8, 15));
    }

    private void planStories() {
        // "Who bought about 1 month ago 10 units of X from us?"
        planted.add(new PlantedSale(DAYS - 1 - 31, 0, LocalTime.of(10, 42), List.of(
                new Prebuilts.Part("Noctua NF-A12x25 PWM Case Fan (120 mm x 25 mm, 12V)", 10),
                new Prebuilts.Part("Noctua NA-SYC1 Y-Splitter Cable 4-pin PWM", 5))));
        // "Find me a white computer case that was sold in the past week."
        planted.add(new PlantedSale(DAYS - 1 - 3, 60, LocalTime.of(15, 20), List.of(
                new Prebuilts.Part("NZXT H6 Flow White ATX mid tower Case", 1),
                new Prebuilts.Part("ARCTIC P12 PWM PST A-RGB White Case Fan (120 mm x 25 mm, 12V)", 3))));
    }

    // ------------------------------------------------------------------ simulation

    private void prepareDemand() {
        sellable = products.toArray(ProductRow[]::new);
        cumulativeWeight = new double[sellable.length];
        double total = 0;
        for (int i = 0; i < sellable.length; i++) {
            total += sellable[i].weight;
            cumulativeWeight[i] = total;
        }
        // expected units sold per day of this product, then cover ~4 weeks
        double linesPerDay = 1.35 * 2.3;
        Map<Long, Integer> bomUse = new HashMap<>();
        for (BomRow b : bom) {
            bomUse.merge(b.componentId(), b.quantity(), Integer::sum);
        }
        for (ProductRow p : products) {
            double perDay = p.weight / total * linesPerDay * 1.4;
            int target = (int) Math.ceil(perDay * 28) + 1 + rnd.nextInt(3);
            if (p.price.doubleValue() > 800) target = Math.min(target, 4);
            target = Math.min(target, 60);
            target += bomUse.getOrDefault(p.id, 0) * 3;
            p.target = p.prebuilt ? 3 : target;
            p.reorderLevel = p.prebuilt ? 1 : Math.max(1, (int) Math.round(target / 3.0));
        }
    }

    private void simulate() {
        for (int day = 0; day < DAYS; day++) {
            LocalDate date = firstDay.plusDays(day);
            if (date.isAfter(today)) break;

            // 1. goods in (morning)
            if (day <= 1) {
                initialDelivery(day);
            } else {
                for (int s = 0; s < suppliers.size(); s++) {
                    if (day >= 21 && (day - 21 - s * 5) % 21 == 0) {
                        reorder(day, s + 1);
                    }
                }
            }
            Map<Long, Integer> reserved = new HashMap<>();
            for (PlantedSale ps : planted) {
                if (ps.day() == day) specialOrder(day, ps, reserved);
            }

            // 2. assemble pre-built PCs (weekdays)
            if (day >= 2 && date.getDayOfWeek().getValue() <= 5) {
                assemble(day, reserved);
            }

            // 3. sales, in time order
            List<LocalTime> times = new ArrayList<>();
            int count = invoicesOn(date);
            for (int i = 0; i < count; i++) {
                times.add(LocalTime.of(9, 0).plusMinutes(rnd.nextInt(10 * 60)));
            }
            List<Object> events = new ArrayList<>();
            events.addAll(times);
            final int d = day;
            planted.stream().filter(ps -> ps.day() == d).forEach(events::add);
            events.sort((a, b) -> timeOf(a).compareTo(timeOf(b)));
            for (Object e : events) {
                LocalTime t = timeOf(e);
                if (date.equals(today) && !date.atTime(t).atZone(zone).isBefore(now.minusMinutes(5))) continue;
                if (e instanceof PlantedSale ps) {
                    plantedInvoice(day, ps, reserved);
                } else if (day >= 1) {
                    randomInvoice(day, t, reserved);
                }
            }
        }
    }

    private static LocalTime timeOf(Object e) {
        return e instanceof PlantedSale ps ? ps.time() : (LocalTime) e;
    }

    private int invoicesOn(LocalDate date) {
        double mean = switch (date.getDayOfWeek()) {
            case SATURDAY -> 1.1;
            case SUNDAY -> 0.25;
            default -> 1.55;
        };
        int month = date.getMonthValue();
        if (month == 11 || month == 12) mean *= 1.4;
        if (month == 7 || month == 8) mean *= 0.85;
        return poisson(mean);
    }

    private void initialDelivery(int day) {
        for (SupplierRow s : suppliers) {
            List<ProductRow> list = products.stream().filter(p -> p.supplierId != null && p.supplierId == s.id()).toList();
            int half = list.size() / 2;
            List<ProductRow> part = day == 0 ? list.subList(0, half) : list.subList(half, list.size());
            Map<ProductRow, Integer> lines = new LinkedHashMap<>();
            part.forEach(p -> lines.put(p, p.target));
            delivery(day, s.id(), lines, LocalTime.of(7, 30 + (int) s.id() * 5));
        }
    }

    private void reorder(int day, long supplierId) {
        Map<ProductRow, Integer> lines = new LinkedHashMap<>();
        for (ProductRow p : products) {
            if (p.supplierId != null && p.supplierId == supplierId && p.stock <= p.reorderLevel) {
                lines.put(p, p.target - p.stock + rnd.nextInt(2));
            }
        }
        if (!lines.isEmpty()) {
            delivery(day, supplierId, lines, LocalTime.of(7, 40 + (int) supplierId * 4));
        }
    }

    /** Extra delivery on the morning of a planted sale, so the quantity really is in stock. */
    private void specialOrder(int day, PlantedSale ps, Map<Long, Integer> reserved) {
        Map<Long, Map<ProductRow, Integer>> bySupplier = new LinkedHashMap<>();
        for (Prebuilts.Part item : ps.items()) {
            ProductRow p = byName(item.productName());
            reserved.merge(p.id, item.quantity(), Integer::sum);
            int missing = reserved.get(p.id) - p.stock;
            if (missing > 0) {
                bySupplier.computeIfAbsent(p.supplierId, k -> new LinkedHashMap<>()).put(p, missing + 2);
            }
        }
        bySupplier.forEach((sid, lines) -> delivery(day, sid, lines, LocalTime.of(8, 10)));
    }

    private void delivery(int day, long supplierId, Map<ProductRow, Integer> lines, LocalTime time) {
        LocalDate date = firstDay.plusDays(day);
        long id = deliveries.size() + 1L;
        int seq = deliverySeqByYear.merge(date.getYear(), 1, Integer::sum);
        String number = "DEL-" + date.getYear() + "-" + String.format("%04d", seq);
        String ref = refPrefix(supplierId) + "-" + (40000 + rnd.nextInt(60000));
        OffsetDateTime ts = at(day, time.getHour(), time.getMinute());
        deliveries.add(new DeliveryRow(id, number, supplierId, date, ref, "manager", ts));
        int lineNo = 0;
        for (Map.Entry<ProductRow, Integer> e : lines.entrySet()) {
            ProductRow p = e.getKey();
            int qty = e.getValue();
            if (qty <= 0) continue;
            double net = p.price.doubleValue() / 1.2;
            BigDecimal cost = round2(net * (0.68 + rnd.nextDouble() * 0.12));
            deliveryLines.add(new DeliveryLineRow(++deliveryLineId, id, ++lineNo, p.id, qty, cost));
            move(p, "DELIVERY", qty, "SUPPLIER_DELIVERY", id, null, ts);
        }
    }

    private void assemble(int day, Map<Long, Integer> reserved) {
        int minute = 0;
        for (ProductRow pc : productsByCategory.get("PREBUILT")) {
            if (pc.stock >= 2) continue;
            int want = pc.target - pc.stock;
            List<BomRow> parts = bomByPrebuilt.get(pc.id);
            int possible = want;
            for (BomRow b : parts) {
                int available = product(b.componentId()).stock - reserved.getOrDefault(b.componentId(), 0);
                possible = Math.min(possible, available / b.quantity());
            }
            if (possible <= 0) continue;
            OffsetDateTime ts = at(day, 8, 30 + Math.min(minute++, 25));
            String note = "Assembled " + possible + "x " + pc.name;
            for (BomRow b : parts) {
                move(product(b.componentId()), "ASSEMBLY_OUT", -possible * b.quantity(), "ASSEMBLY", pc.id, note, ts);
            }
            move(pc, "ASSEMBLY_IN", possible, "ASSEMBLY", pc.id, note, ts);
        }
    }

    private void randomInvoice(int day, LocalTime time, Map<Long, Integer> reserved) {
        int customerIndex = pickCustomer(day);
        if (customerIndex < 0) return;
        boolean business = "BUSINESS".equals(customers.get(customerIndex).type());
        Map<ProductRow, Integer> basket = new LinkedHashMap<>();

        if (!business && rnd.nextDouble() < 0.08) {
            buildBasket(basket, reserved);
        } else {
            int lines = weightedLines();
            for (int i = 0; i < lines; i++) {
                for (int attempt = 0; attempt < 6; attempt++) {
                    ProductRow p = pickProduct();
                    if (basket.containsKey(p)) continue;
                    int available = p.stock - reserved.getOrDefault(p.id, 0);
                    if (available <= 0) continue;
                    basket.put(p, Math.min(available, quantityFor(p, business)));
                    break;
                }
            }
        }
        if (!basket.isEmpty()) {
            invoice(day, time, customerIndex, basket, business);
        }
    }

    /** A customer buying the parts for a complete PC: compatible CPU, board and memory. */
    private void buildBasket(Map<ProductRow, Integer> basket, Map<Long, Integer> reserved) {
        Predicate<ProductRow> inStock = p -> p.stock - reserved.getOrDefault(p.id, 0) > 0;
        ProductRow cpu = pickFrom("CPU", inStock);
        if (cpu == null) return;
        basket.put(cpu, 1);
        ProductRow board = pickFrom("MOBO", inStock.and(m -> m.attrs.get("socket").equals(cpu.attrs.get("socket"))));
        if (board == null) return;
        basket.put(board, 1);
        ProductRow ram = pickFrom("RAM", inStock.and(r -> r.attrs.get("memory_type").equals(board.attrs.get("memory_type"))));
        if (ram != null) basket.put(ram, 1);
        for (String cat : new String[]{"SSD", "PSU", "CASE", "COOLER"}) {
            ProductRow p = pickFrom(cat, inStock);
            if (p != null) basket.put(p, 1);
        }
        if (rnd.nextDouble() < 0.6) {
            ProductRow gpu = pickFrom("GPU", inStock);
            if (gpu != null) basket.put(gpu, 1);
        }
    }

    private ProductRow pickFrom(String category, Predicate<ProductRow> filter) {
        List<ProductRow> candidates = productsByCategory.get(category).stream().filter(filter).toList();
        if (candidates.isEmpty()) return null;
        double total = candidates.stream().mapToDouble(p -> p.weight).sum();
        double r = rnd.nextDouble() * total;
        for (ProductRow p : candidates) {
            r -= p.weight;
            if (r <= 0) return p;
        }
        return candidates.getLast();
    }

    private void plantedInvoice(int day, PlantedSale ps, Map<Long, Integer> reserved) {
        Map<ProductRow, Integer> basket = new LinkedHashMap<>();
        for (Prebuilts.Part item : ps.items()) {
            ProductRow p = byName(item.productName());
            basket.put(p, item.quantity());
            reserved.merge(p.id, -item.quantity(), Integer::sum);
        }
        boolean business = "BUSINESS".equals(customers.get(ps.customerIndex()).type());
        invoice(day, ps.time(), ps.customerIndex(), basket, business);
    }

    private void invoice(int day, LocalTime time, int customerIndex, Map<ProductRow, Integer> basket, boolean business) {
        LocalDate date = firstDay.plusDays(day);
        long id = invoices.size() + 1L;
        int seq = invoiceSeqByYear.merge(date.getYear(), 1, Integer::sum);
        String number = "INV-" + date.getYear() + "-" + String.format("%05d", seq);
        OffsetDateTime ts = at(day, time.getHour(), time.getMinute());
        BigDecimal discount = BigDecimal.ZERO;
        if (business) {
            discount = BigDecimal.valueOf(new int[]{0, 0, 5, 5, 10}[rnd.nextInt(5)]);
        } else if (rnd.nextDouble() < 0.07) {
            discount = BigDecimal.valueOf(5);
        }
        BigDecimal gross = BigDecimal.ZERO;
        int lineNo = 0;
        for (Map.Entry<ProductRow, Integer> e : basket.entrySet()) {
            ProductRow p = e.getKey();
            int qty = e.getValue();
            BigDecimal lineTotal = p.price.multiply(BigDecimal.valueOf(qty))
                    .multiply(BigDecimal.ONE.subtract(discount.movePointLeft(2)))
                    .setScale(2, RoundingMode.HALF_UP);
            gross = gross.add(lineTotal);
            invoiceLines.add(new InvoiceLineRow(++invoiceLineId, id, ++lineNo, p.id, qty, p.price, discount, lineTotal));
            move(p, "SALE", -qty, "SALES_INVOICE", id, null, ts);
        }
        BigDecimal net = gross.divide(VAT_DIVISOR, 2, RoundingMode.HALF_UP);
        String payment = business ? (rnd.nextDouble() < 0.8 ? "BANK_TRANSFER" : "CARD") : (rnd.nextDouble() < 0.7 ? "CARD" : "CASH");
        boolean recent = day > DAYS - 1 - 30;
        String status = "BANK_TRANSFER".equals(payment) && recent && rnd.nextDouble() < 0.6 ? "OPEN" : "PAID";
        String createdBy = rnd.nextDouble() < 0.7 ? "sales" : "manager";
        invoices.add(new InvoiceRow(id, number, customers.get(customerIndex).id(), date, status, payment, net,
                gross.subtract(net), gross, createdBy, ts));
    }

    private void move(ProductRow p, String type, int qty, String refType, Long refId, String note, OffsetDateTime ts) {
        p.stock += qty;
        if (p.stock < 0) {
            throw new IllegalStateException("Negative stock for " + p.name);
        }
        movements.add(new MovementRow(++movementId, p.id, type, qty, p.stock, refType, refId, note, ts));
    }

    // ------------------------------------------------------------------ random helpers

    private int pickCustomer(int day) {
        double total = 0;
        double[] w = new double[customers.size()];
        for (int i = 0; i < w.length; i++) {
            if (customerCreatedDay[i] > day) continue;
            w[i] = "BUSINESS".equals(customers.get(i).type()) ? 2.5 : 1.0;
            total += w[i];
        }
        if (total == 0) return -1;
        double r = rnd.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (w[i] > 0 && r <= 0) return i;
        }
        return -1;
    }

    private ProductRow pickProduct() {
        double r = rnd.nextDouble() * cumulativeWeight[cumulativeWeight.length - 1];
        int i = Arrays.binarySearch(cumulativeWeight, r);
        return sellable[i < 0 ? -i - 1 : i];
    }

    private int weightedLines() {
        int[] weights = {40, 25, 15, 10, 6, 4};
        int r = rnd.nextInt(100);
        for (int i = 0; i < weights.length; i++) {
            r -= weights[i];
            if (r < 0) return i + 1;
        }
        return 1;
    }

    private int quantityFor(ProductRow p, boolean business) {
        double price = p.price.doubleValue();
        if (business) {
            if (price < 50) return rnd.nextDouble() < 0.15 ? 10 : 1 + rnd.nextInt(6);
            if (price < 300) return 1 + rnd.nextInt(4);
            return 1 + (rnd.nextDouble() < 0.25 ? 1 : 0);
        }
        if ("FAN".equals(p.categoryCode)) return 1 + rnd.nextInt(4);
        if (price < 30) return 1 + (rnd.nextDouble() < 0.3 ? 1 : 0);
        return 1;
    }

    private int poisson(double mean) {
        double l = Math.exp(-mean);
        int k = 0;
        double p = 1;
        do {
            k++;
            p *= rnd.nextDouble();
        } while (p > l);
        return k - 1;
    }

    private OffsetDateTime at(int day, int hour, int minute) {
        return firstDay.plusDays(day).atTime(hour, minute, rnd.nextInt(60)).atZone(zone).toOffsetDateTime();
    }

    private ProductRow byName(String name) {
        ProductRow p = productsByName.get(name);
        if (p == null) throw new IllegalStateException("Unknown product: " + name);
        return p;
    }

    private ProductRow product(long id) {
        return products.get((int) id - 1);
    }

    private static String refPrefix(long supplierId) {
        return switch ((int) supplierId) {
            case 1 -> "RSD";
            case 2 -> "GCW";
            case 3 -> "SPP";
            default -> "APT";
        };
    }

    private static String phonePrefix(String cc) {
        return switch (cc) {
            case "AT" -> "+43";
            case "DE" -> "+49";
            case "CZ" -> "+420";
            case "SK" -> "+421";
            case "HU" -> "+36";
            case "SI" -> "+386";
            case "HR" -> "+385";
            case "PL" -> "+48";
            case "NL" -> "+31";
            case "BE" -> "+32";
            case "FR" -> "+33";
            case "IT" -> "+39";
            case "ES" -> "+34";
            case "PT" -> "+351";
            case "DK" -> "+45";
            case "SE" -> "+46";
            case "FI" -> "+358";
            default -> "+353";
        };
    }

    private static String ascii(String s) {
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replace("ł", "l").replace("ø", "o").replace("'", "");
    }

    /** Retail-style prices: 9.99 below 20 EUR, otherwise ending in 9 or 9.90. */
    private static double roundRetail(double price) {
        if (price < 20) return Math.floor(price) + 0.99;
        if (price < 200) return Math.round(price / 5.0) * 5 - 0.10;
        return Math.round(price / 10.0) * 10 - 1;
    }

    private static BigDecimal round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

}
