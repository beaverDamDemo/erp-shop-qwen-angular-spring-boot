package com.portfolio.erpqwen.computerpartsshop.seed;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The demo shop's product range: real brands and model names with approximate
 * specs and EUR retail prices (demo data, not a price list). Built in code so
 * every seeding produces the same catalog.
 */
final class Catalog {

    record Category(String code, String name, int supplier, double demand) {
    }

    record Item(String category, String brand, String name, double price, Map<String, Object> attrs) {
    }

    /** supplier: 1-based index into {@link #SUPPLIERS}; 0 = assembled in-house. demand: relative sales weight. */
    static final List<Category> CATEGORIES = List.of(
            new Category("CPU", "Processors", 1, 1.0),
            new Category("GPU", "Graphics cards", 1, 1.0),
            new Category("MOBO", "Motherboards", 1, 0.9),
            new Category("RAM", "Memory", 1, 1.1),
            new Category("SSD", "SSDs", 2, 1.3),
            new Category("HDD", "Hard drives", 2, 0.4),
            new Category("PSU", "Power supplies", 2, 0.8),
            new Category("COOLER", "CPU coolers", 2, 0.8),
            new Category("FAN", "Case fans", 2, 1.2),
            new Category("CASE", "Cases", 4, 0.8),
            new Category("MONITOR", "Monitors", 3, 0.7),
            new Category("KEYBOARD", "Keyboards", 3, 0.7),
            new Category("MOUSE", "Mice", 3, 0.9),
            new Category("HEADSET", "Headsets", 3, 0.5),
            new Category("MOUSEPAD", "Mouse pads", 3, 0.6),
            new Category("WEBCAM", "Webcams & speakers", 3, 0.3),
            new Category("EXTSTORAGE", "External storage & memory cards", 4, 0.8),
            new Category("NETWORK", "Networking", 4, 0.4),
            new Category("CABLE", "Cables & adapters", 4, 1.4),
            new Category("ACCESSORY", "PC accessories", 4, 1.0),
            new Category("SOFTWARE", "Software", 4, 0.5),
            new Category("PREBUILT", "Mythic Chipworks pre-built PCs", 0, 0.5));

    record SupplierInfo(String name, String contact, String city, String country, String emailDomain, String phone) {
    }

    /** Fictional distributors. */
    static final List<SupplierInfo> SUPPLIERS = List.of(
            new SupplierInfo("Runestone Distribution B.V.", "Anouk de Vries", "Utrecht", "Netherlands", "runestone-distribution.example", "+31 30 555 0142"),
            new SupplierInfo("Gryphon Components Wholesale GmbH", "Jonas Albrecht", "Leipzig", "Germany", "gryphon-components.example", "+49 341 555 0187"),
            new SupplierInfo("Silverpine Peripherals Sp. z o.o.", "Marta Wiśniewska", "Wrocław", "Poland", "silverpine-peripherals.example", "+48 71 555 0123"),
            new SupplierInfo("Atlas Peak Trading s.r.o.", "Tomáš Novák", "Brno", "Czech Republic", "atlaspeak-trading.example", "+420 5 5550 0168"));

    private final List<Item> items = new ArrayList<>();

    static List<Item> build() {
        Catalog c = new Catalog();
        c.cpus();
        c.gpus();
        c.motherboards();
        c.memory();
        c.ssds();
        c.hdds();
        c.psus();
        c.coolers();
        c.fans();
        c.cases();
        c.monitors();
        c.keyboards();
        c.mice();
        c.headsets();
        c.mousepads();
        c.webcamsAndSpeakers();
        c.externalStorage();
        c.networking();
        c.cables();
        c.accessories();
        c.software();
        return c.items;
    }

    // ---------------------------------------------------------------- helpers

    private void add(String cat, String brand, String name, double price, Object... kv) {
        items.add(new Item(cat, brand, name, price, map(kv)));
    }

    static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static String tb(int gb) {
        return gb >= 1000 ? (gb / 1000) + "TB" : gb + "GB";
    }

    // ---------------------------------------------------------------- CPUs

    private void cpus() {
        Object[][] amd = {
                {"Ryzen 5 5600", "AM4", 6, 12, 4.4, 65, false, 99},
                {"Ryzen 7 5700X", "AM4", 8, 16, 4.6, 65, false, 139},
                {"Ryzen 7 5800X3D", "AM4", 8, 16, 4.5, 105, false, 289},
                {"Ryzen 5 7600", "AM5", 6, 12, 5.1, 65, true, 179},
                {"Ryzen 5 7600X", "AM5", 6, 12, 5.3, 105, true, 199},
                {"Ryzen 7 7700", "AM5", 8, 16, 5.3, 65, true, 239},
                {"Ryzen 7 7700X", "AM5", 8, 16, 5.4, 105, true, 259},
                {"Ryzen 7 7800X3D", "AM5", 8, 16, 5.0, 120, true, 379},
                {"Ryzen 9 7900X", "AM5", 12, 24, 5.6, 170, true, 359},
                {"Ryzen 9 7950X", "AM5", 16, 32, 5.7, 170, true, 499},
                {"Ryzen 5 8600G", "AM5", 6, 12, 5.0, 65, true, 199},
                {"Ryzen 7 8700G", "AM5", 8, 16, 5.1, 65, true, 289},
                {"Ryzen 5 9600X", "AM5", 6, 12, 5.4, 65, true, 249},
                {"Ryzen 7 9700X", "AM5", 8, 16, 5.5, 65, true, 329},
                {"Ryzen 7 9800X3D", "AM5", 8, 16, 5.2, 120, true, 499},
                {"Ryzen 9 9900X", "AM5", 12, 24, 5.6, 120, true, 429},
                {"Ryzen 9 9950X", "AM5", 16, 32, 5.7, 170, true, 599},
                {"Ryzen 9 9950X3D", "AM5", 16, 32, 5.7, 170, true, 699},
        };
        for (Object[] r : amd) {
            add("CPU", "AMD", "AMD " + r[0] + " Processor (Box)", ((Number) r[7]).doubleValue(),
                    "socket", r[1], "cores", r[2], "threads", r[3], "boost_ghz", r[4], "tdp_w", r[5], "integrated_graphics", r[6]);
        }
        Object[][] intel = {
                {"Core i3-14100F", "LGA1700", 4, 8, 4.7, 58, false, 99},
                {"Core i5-14400F", "LGA1700", 10, 16, 4.7, 65, false, 159},
                {"Core i5-14600KF", "LGA1700", 14, 20, 5.3, 125, false, 229},
                {"Core i5-14600K", "LGA1700", 14, 20, 5.3, 125, true, 249},
                {"Core i7-14700F", "LGA1700", 20, 28, 5.4, 65, false, 329},
                {"Core i7-14700K", "LGA1700", 20, 28, 5.6, 125, true, 379},
                {"Core i9-14900K", "LGA1700", 24, 32, 6.0, 125, true, 499},
                {"Core Ultra 5 225", "LGA1851", 10, 10, 4.9, 65, true, 229},
                {"Core Ultra 5 245K", "LGA1851", 14, 14, 5.2, 125, true, 299},
                {"Core Ultra 7 265K", "LGA1851", 20, 20, 5.5, 125, true, 389},
                {"Core Ultra 9 285K", "LGA1851", 24, 24, 5.7, 125, true, 599},
        };
        for (Object[] r : intel) {
            add("CPU", "Intel", "Intel " + r[0] + " Processor (Box)", ((Number) r[7]).doubleValue(),
                    "socket", r[1], "cores", r[2], "threads", r[3], "boost_ghz", r[4], "tdp_w", r[5], "integrated_graphics", r[6]);
        }
    }

    // ---------------------------------------------------------------- GPUs

    private void gpus() {
        // chip, vram, base price, tdp, tier (0 entry .. 3 flagship)
        Object[][] nvidia = {
                {"GeForce RTX 4060", 8, 299, 115, 0},
                {"GeForce RTX 5060", 8, 319, 145, 0},
                {"GeForce RTX 5060 Ti", 16, 459, 180, 1},
                {"GeForce RTX 5070", 12, 619, 250, 1},
                {"GeForce RTX 5070 Ti", 16, 879, 300, 2},
                {"GeForce RTX 5080", 16, 1199, 360, 2},
                {"GeForce RTX 5090", 32, 2399, 575, 3},
        };
        Object[][] nvidiaBoards = { // brand, prefix, suffix, extra price, color, length, min tier, max tier
                {"MSI", "MSI", "VENTUS 2X OC", 0, "black", 230, 0, 1},
                {"MSI", "MSI", "GAMING TRIO OC", 60, "black", 338, 1, 3},
                {"ASUS", "ASUS PRIME", "OC", 20, "black", 304, 0, 2},
                {"ASUS", "ASUS TUF Gaming", "OC", 70, "black", 329, 1, 3},
                {"ASUS", "ASUS ROG Astral", "OC", 250, "black", 358, 2, 3},
                {"Gigabyte", "Gigabyte", "WINDFORCE OC", 0, "black", 281, 0, 2},
                {"Gigabyte", "Gigabyte", "AERO OC", 50, "white", 304, 1, 2},
                {"Zotac", "ZOTAC GAMING", "Twin Edge", -10, "black", 221, 0, 1},
                {"Zotac", "ZOTAC GAMING", "SOLID OC", 30, "black", 332, 2, 3},
                {"PNY", "PNY", "OC Triple Fan", 10, "black", 329, 1, 2},
                {"Palit", "Palit", "GamingPro OC", 5, "black", 329, 0, 2},
                {"Inno3D", "INNO3D", "X3 OC", 0, "black", 300, 0, 3},
                {"Gainward", "Gainward", "Phoenix GS", 15, "black", 332, 1, 3},
        };
        for (Object[] chip : nvidia) {
            int tier = (int) chip[4];
            for (Object[] b : nvidiaBoards) {
                if (tier < (int) b[6] || tier > (int) b[7]) continue;
                double price = ((Number) chip[2]).doubleValue() + ((Number) b[3]).doubleValue() * (tier + 1);
                add("GPU", (String) b[0], b[1] + " " + chip[0] + " " + chip[1] + "GB " + b[2], price,
                        "chipset", chip[0], "chip_maker", "NVIDIA", "memory_gb", chip[1], "memory_type", "GDDR" + (((String) chip[0]).contains("40") ? "6" : "7"),
                        "tdp_w", chip[3], "length_mm", b[5], "color", b[4], "pcie", "PCIe " + (((String) chip[0]).contains("40") ? "4.0" : "5.0") + " x16");
            }
        }
        Object[][] amd = {
                {"Radeon RX 7600", 8, 259, 165, 0},
                {"Radeon RX 9060 XT", 16, 389, 160, 0},
                {"Radeon RX 7800 XT", 16, 499, 263, 1},
                {"Radeon RX 9070", 16, 619, 220, 1},
                {"Radeon RX 9070 XT", 16, 699, 304, 2},
        };
        Object[][] amdBoards = {
                {"Sapphire", "Sapphire PULSE", "", 0, "black", 280, 0, 2},
                {"Sapphire", "Sapphire NITRO+", "", 60, "black", 320, 1, 2},
                {"PowerColor", "PowerColor Hellhound", "", 10, "black", 322, 0, 2},
                {"PowerColor", "PowerColor Hellhound Spectral White", "", 30, "white", 322, 1, 2},
                {"PowerColor", "PowerColor Red Devil", "", 70, "black", 340, 2, 2},
                {"XFX", "XFX Swift", "", -5, "black", 300, 0, 2},
                {"ASUS", "ASUS TUF Gaming", "OC", 50, "black", 330, 1, 2},
                {"ASRock", "ASRock Steel Legend", "", 15, "white", 304, 0, 2},
                {"ASRock", "ASRock Challenger", "", -10, "black", 269, 0, 1},
                {"Gigabyte", "Gigabyte GAMING OC", "", 40, "black", 288, 0, 2},
        };
        for (Object[] chip : amd) {
            int tier = (int) chip[4];
            for (Object[] b : amdBoards) {
                if (tier < (int) b[6] || tier > (int) b[7]) continue;
                double price = ((Number) chip[2]).doubleValue() + ((Number) b[3]).doubleValue() * (tier + 1);
                String suffix = ((String) b[2]).isEmpty() ? "" : " " + b[2];
                add("GPU", (String) b[0], b[1] + " " + chip[0] + " " + chip[1] + "GB" + suffix, price,
                        "chipset", chip[0], "chip_maker", "AMD", "memory_gb", chip[1], "memory_type", "GDDR6",
                        "tdp_w", chip[3], "length_mm", b[5], "color", b[4], "pcie", "PCIe " + (((String) chip[0]).contains("90") ? "5.0" : "4.0") + " x16");
            }
        }
    }

    // ---------------------------------------------------------------- Motherboards

    private void motherboards() {
        Object[][] boards = { // brand, name, socket, chipset, form factor, ram, color, wifi, price
                {"ASUS", "ROG STRIX X870E-E GAMING WIFI", "AM5", "X870E", "ATX", "DDR5", "black", true, 499},
                {"ASUS", "TUF GAMING X870-PLUS WIFI", "AM5", "X870", "ATX", "DDR5", "black", true, 279},
                {"ASUS", "ROG STRIX B650-A GAMING WIFI", "AM5", "B650", "ATX", "DDR5", "white", true, 229},
                {"ASUS", "PRIME B650M-A WIFI II", "AM5", "B650", "Micro-ATX", "DDR5", "black", true, 159},
                {"ASUS", "ROG STRIX B650E-I GAMING WIFI", "AM5", "B650E", "Mini-ITX", "DDR5", "black", true, 299},
                {"MSI", "MAG X870 TOMAHAWK WIFI", "AM5", "X870", "ATX", "DDR5", "black", true, 299},
                {"MSI", "MAG B650 TOMAHAWK WIFI", "AM5", "B650", "ATX", "DDR5", "black", true, 199},
                {"MSI", "B850 GAMING PLUS WIFI", "AM5", "B850", "ATX", "DDR5", "black", true, 189},
                {"MSI", "PRO B650M-A WIFI", "AM5", "B650", "Micro-ATX", "DDR5", "black", true, 149},
                {"Gigabyte", "X870E AORUS MASTER", "AM5", "X870E", "ATX", "DDR5", "black", true, 549},
                {"Gigabyte", "B650 AORUS ELITE AX", "AM5", "B650", "ATX", "DDR5", "black", true, 199},
                {"Gigabyte", "B650M AORUS ELITE AX ICE", "AM5", "B650", "Micro-ATX", "DDR5", "white", true, 189},
                {"Gigabyte", "B850 AORUS ELITE WIFI7", "AM5", "B850", "ATX", "DDR5", "black", true, 229},
                {"ASRock", "B650M Pro RS", "AM5", "B650", "Micro-ATX", "DDR5", "white", false, 129},
                {"ASRock", "X870 Steel Legend WiFi", "AM5", "X870", "ATX", "DDR5", "white", true, 259},
                {"ASRock", "B650I Lightning WiFi", "AM5", "B650", "Mini-ITX", "DDR5", "black", true, 209},
                {"MSI", "MAG B550 TOMAHAWK", "AM4", "B550", "ATX", "DDR4", "black", false, 149},
                {"ASUS", "TUF GAMING B550-PLUS WIFI II", "AM4", "B550", "ATX", "DDR4", "black", true, 159},
                {"Gigabyte", "B550 AORUS ELITE V2", "AM4", "B550", "ATX", "DDR4", "black", false, 129},
                {"ASRock", "B550M Pro4", "AM4", "B550", "Micro-ATX", "DDR4", "black", false, 99},
                {"ASUS", "PRIME Z790-P WIFI", "LGA1700", "Z790", "ATX", "DDR5", "black", true, 209},
                {"ASUS", "ROG STRIX Z790-E GAMING WIFI II", "LGA1700", "Z790", "ATX", "DDR5", "black", true, 449},
                {"MSI", "PRO Z790-A MAX WIFI", "LGA1700", "Z790", "ATX", "DDR5", "white", true, 229},
                {"MSI", "MAG B760 TOMAHAWK WIFI", "LGA1700", "B760", "ATX", "DDR5", "black", true, 179},
                {"Gigabyte", "B760M DS3H DDR4", "LGA1700", "B760", "Micro-ATX", "DDR4", "black", false, 99},
                {"Gigabyte", "Z790 AORUS ELITE AX", "LGA1700", "Z790", "ATX", "DDR5", "black", true, 249},
                {"ASRock", "B760M Pro RS", "LGA1700", "B760", "Micro-ATX", "DDR5", "white", false, 119},
                {"ASUS", "ROG STRIX Z890-E GAMING WIFI", "LGA1851", "Z890", "ATX", "DDR5", "black", true, 499},
                {"ASUS", "PRIME Z890-P WIFI", "LGA1851", "Z890", "ATX", "DDR5", "black", true, 239},
                {"MSI", "MAG Z890 TOMAHAWK WIFI", "LGA1851", "Z890", "ATX", "DDR5", "black", true, 309},
                {"MSI", "PRO B860-P WIFI", "LGA1851", "B860", "ATX", "DDR5", "black", true, 169},
                {"Gigabyte", "Z890 AORUS ELITE WIFI7", "LGA1851", "Z890", "ATX", "DDR5", "black", true, 279},
                {"Gigabyte", "B860M AORUS ELITE WIFI6E ICE", "LGA1851", "B860", "Micro-ATX", "DDR5", "white", true, 189},
        };
        for (Object[] b : boards) {
            add("MOBO", (String) b[0], b[0] + " " + b[1], ((Number) b[8]).doubleValue(),
                    "socket", b[2], "chipset", b[3], "form_factor", b[4], "memory_type", b[5], "color", b[6], "wifi", b[7]);
        }
    }

    // ---------------------------------------------------------------- Memory

    private void memory() {
        Object[][] ddr5 = { // brand, series, colors, base price per 32GB, cl at 6000
                {"Corsair", "Vengeance RGB", new String[]{"black", "white"}, 119},
                {"Corsair", "Vengeance", new String[]{"black"}, 104},
                {"Kingston", "FURY Beast RGB", new String[]{"black", "white"}, 112},
                {"Kingston", "FURY Beast", new String[]{"black", "white"}, 99},
                {"Kingston", "FURY Renegade RGB", new String[]{"black"}, 139},
                {"G.Skill", "Trident Z5 RGB", new String[]{"black", "silver"}, 129},
                {"G.Skill", "Trident Z5 Neo RGB", new String[]{"black", "white"}, 132},
                {"G.Skill", "Flare X5", new String[]{"black"}, 102},
                {"Crucial", "Pro", new String[]{"black"}, 95},
                {"TeamGroup", "T-Force Delta RGB", new String[]{"black", "white"}, 109},
        };
        int[][] kits = {{2, 16, 6000, 30}, {2, 32, 6000, 30}, {2, 16, 6400, 32}, {2, 32, 6400, 32}, {2, 48, 6000, 30}};
        for (Object[] s : ddr5) {
            for (String color : (String[]) s[2]) {
                for (int[] k : kits) {
                    if (k[2] == 6400 && !((String) s[1]).matches(".*(RGB|Renegade).*")) continue;
                    if (k[1] == 48 && !"black".equals(color)) continue;
                    int total = k[0] * k[1];
                    double price = ((Number) s[3]).doubleValue() * (total / 32.0) * (total > 32 ? 0.95 : 1) + (k[2] == 6400 ? 15 : 0) + ("white".equals(color) ? 5 : 0);
                    String colorName = color.equals("black") ? "" : " " + capitalize(color);
                    add("RAM", (String) s[0], s[0] + " " + s[1] + colorName + " " + total + "GB (" + k[0] + "x" + k[1] + "GB) DDR5-" + k[2] + " CL" + k[3],
                            price, "memory_type", "DDR5", "capacity_gb", total, "modules", k[0], "speed_mts", k[2], "cas_latency", k[3],
                            "color", color, "rgb", ((String) s[1]).contains("RGB"));
                }
            }
        }
        Object[][] ddr4 = {
                {"Corsair", "Vengeance LPX", "black", 3200, 16, 39}, {"Corsair", "Vengeance LPX", "black", 3600, 32, 74},
                {"Corsair", "Vengeance RGB PRO", "black", 3600, 32, 89}, {"Corsair", "Vengeance RGB PRO", "white", 3600, 32, 92},
                {"Kingston", "FURY Beast", "black", 3200, 16, 37}, {"Kingston", "FURY Beast", "black", 3600, 32, 69},
                {"G.Skill", "Ripjaws V", "black", 3600, 32, 66}, {"G.Skill", "Trident Z RGB", "silver", 3600, 32, 89},
                {"Crucial", "Pro", "black", 3200, 32, 64},
        };
        for (Object[] s : ddr4) {
            int total = (int) s[4];
            add("RAM", (String) s[0], s[0] + " " + s[1] + ("black".equals(s[2]) ? "" : " " + capitalize((String) s[2])) + " " + total + "GB (2x" + total / 2 + "GB) DDR4-" + s[3],
                    ((Number) s[5]).doubleValue(), "memory_type", "DDR4", "capacity_gb", total, "modules", 2, "speed_mts", s[3],
                    "color", s[2], "rgb", ((String) s[1]).contains("RGB"));
        }
    }

    // ---------------------------------------------------------------- Storage

    private void ssds() {
        Object[][] lines = { // brand, model, interface, read MB/s, price per TB, capacities
                {"Samsung", "990 PRO", "PCIe 4.0 x4 NVMe", 7450, 109, new int[]{1000, 2000, 4000}},
                {"Samsung", "990 EVO Plus", "PCIe 4.0 x4 NVMe", 7250, 79, new int[]{1000, 2000, 4000}},
                {"Samsung", "9100 PRO", "PCIe 5.0 x4 NVMe", 14700, 159, new int[]{1000, 2000, 4000}},
                {"Samsung", "990 PRO with Heatsink", "PCIe 4.0 x4 NVMe", 7450, 119, new int[]{1000, 2000, 4000}},
                {"WD_BLACK", "SN850X with Heatsink", "PCIe 4.0 x4 NVMe", 7300, 99, new int[]{1000, 2000, 4000}},
                {"Kingston", "FURY Renegade with Heatsink", "PCIe 4.0 x4 NVMe", 7300, 104, new int[]{1000, 2000, 4000}},
                {"WD_BLACK", "SN850X", "PCIe 4.0 x4 NVMe", 7300, 89, new int[]{1000, 2000, 4000}},
                {"WD_BLACK", "SN7100", "PCIe 4.0 x4 NVMe", 7250, 74, new int[]{500, 1000, 2000, 4000}},
                {"WD", "Blue SN5000", "PCIe 4.0 x4 NVMe", 5150, 64, new int[]{500, 1000, 2000}},
                {"Crucial", "T500", "PCIe 4.0 x4 NVMe", 7400, 79, new int[]{1000, 2000}},
                {"Crucial", "P3 Plus", "PCIe 4.0 x4 NVMe", 5000, 59, new int[]{500, 1000, 2000, 4000}},
                {"Crucial", "T705", "PCIe 5.0 x4 NVMe", 14500, 169, new int[]{1000, 2000, 4000}},
                {"Kingston", "NV3", "PCIe 4.0 x4 NVMe", 6000, 57, new int[]{500, 1000, 2000, 4000}},
                {"Kingston", "KC3000", "PCIe 4.0 x4 NVMe", 7000, 84, new int[]{1000, 2000, 4000}},
                {"Kingston", "FURY Renegade", "PCIe 4.0 x4 NVMe", 7300, 94, new int[]{1000, 2000, 4000}},
                {"Lexar", "NM790", "PCIe 4.0 x4 NVMe", 7400, 69, new int[]{1000, 2000, 4000}},
                {"Seagate", "FireCuda 530R", "PCIe 4.0 x4 NVMe", 7400, 99, new int[]{1000, 2000, 4000}},
                {"Samsung", "870 EVO", "SATA III", 560, 79, new int[]{500, 1000, 2000, 4000}},
                {"Crucial", "MX500", "SATA III", 560, 64, new int[]{500, 1000, 2000, 4000}},
        };
        for (Object[] l : lines) {
            boolean sata = "SATA III".equals(l[2]);
            for (int gb : (int[]) l[5]) {
                double price = ((Number) l[4]).doubleValue() * Math.max(0.6, gb / 1000.0) * (gb >= 4000 ? 0.95 : 1) + 10;
                add("SSD", (String) l[0], l[0] + " " + l[1] + " " + tb(gb) + (sata ? " 2.5\" SATA SSD" : " M.2 NVMe SSD"), price,
                        "capacity_gb", gb, "interface", l[2], "form_factor", sata ? "2.5 inch" : "M.2 2280", "read_mbps", l[3]);
            }
        }
    }

    private void hdds() {
        Object[][] lines = { // brand, model, rpm, use, price per TB, capacities
                {"Seagate", "BarraCuda", 7200, "desktop", 22, new int[]{2, 4, 8}},
                {"Seagate", "IronWolf", 5400, "NAS", 26, new int[]{4, 8, 12}},
                {"WD", "Blue", 5400, "desktop", 23, new int[]{2, 4}},
                {"WD", "Red Plus", 5400, "NAS", 27, new int[]{4, 8, 12}},
                {"Toshiba", "N300", 7200, "NAS", 24, new int[]{8, 12, 16}},
        };
        for (Object[] l : lines) {
            for (int t : (int[]) l[5]) {
                add("HDD", (String) l[0], l[0] + " " + l[1] + " " + t + "TB 3.5\" Hard Drive", ((Number) l[4]).doubleValue() * t + 25,
                        "capacity_gb", t * 1000, "interface", "SATA III", "form_factor", "3.5 inch", "rpm", l[2], "use", l[3]);
            }
        }
    }

    // ---------------------------------------------------------------- PSUs

    private void psus() {
        Object[][] lines = { // brand, model template, efficiency, form factor, color, wattages, price per 100W
                {"Corsair", "RM%de", "80 PLUS Gold", "ATX", "black", new int[]{750, 850, 1000}, 13.5},
                {"Corsair", "RM%dx", "80 PLUS Gold", "ATX", "black", new int[]{850, 1000, 1200}, 15.5},
                {"Corsair", "RM%dx White", "80 PLUS Gold", "ATX", "white", new int[]{850, 1000}, 16.5},
                {"Corsair", "CX%d", "80 PLUS Bronze", "ATX", "black", new int[]{650, 750}, 10.5},
                {"Corsair", "SF%d Platinum", "80 PLUS Platinum", "SFX", "black", new int[]{750, 1000}, 22},
                {"be quiet!", "Pure Power 12 M %dW", "80 PLUS Gold", "ATX", "black", new int[]{650, 750, 850, 1000}, 13},
                {"be quiet!", "Straight Power 12 %dW", "80 PLUS Platinum", "ATX", "black", new int[]{850, 1000}, 18},
                {"be quiet!", "Dark Power 13 %dW", "80 PLUS Titanium", "ATX", "black", new int[]{1000}, 26},
                {"Seasonic", "FOCUS GX-%d (ATX 3)", "80 PLUS Gold", "ATX", "black", new int[]{650, 750, 850, 1000}, 14},
                {"Seasonic", "VERTEX GX-%d", "80 PLUS Gold", "ATX", "black", new int[]{1000, 1200}, 17},
                {"MSI", "MAG A%dGL PCIE5", "80 PLUS Gold", "ATX", "black", new int[]{750, 850}, 12},
                {"MSI", "MPG A%dG PCIE5", "80 PLUS Gold", "ATX", "black", new int[]{1000}, 15},
                {"NZXT", "C%d Gold (2024)", "80 PLUS Gold", "ATX", "black", new int[]{850, 1000}, 14},
                {"Lian Li", "EDGE EG%d", "80 PLUS Platinum", "ATX", "white", new int[]{1000, 1300}, 21},
                {"ASUS", "ROG STRIX %dW Gold Aura Edition", "80 PLUS Gold", "ATX", "black", new int[]{850, 1000}, 17},
                {"Cooler Master", "MWE Gold %d V2", "80 PLUS Gold", "ATX", "black", new int[]{750, 850}, 11},
        };
        for (Object[] l : lines) {
            for (int w : (int[]) l[5]) {
                String model = String.format((String) l[1], w);
                add("PSU", (String) l[0], l[0] + " " + model + " Power Supply", ((Number) l[6]).doubleValue() * w / 100.0,
                        "wattage_w", w, "efficiency", l[2], "form_factor", l[3], "modular", model.startsWith("CX") ? "non-modular" : "fully modular",
                        "color", l[4], "atx_version", "3.1", "pcie5_12v2x6", !model.startsWith("CX"));
            }
        }
    }

    // ---------------------------------------------------------------- Coolers

    private void coolers() {
        Object[][] air = { // brand, name, height, fan size, fan thickness, fan count, color, price
                {"Noctua", "NH-D15 G2", 168, 140, 25, 2, "brown", 149},
                {"Noctua", "NH-D15 chromax.black", 165, 140, 25, 2, "black", 129},
                {"Noctua", "NH-U12S redux", 158, 120, 25, 1, "grey", 49},
                {"Noctua", "NH-U12A chromax.black", 158, 120, 25, 2, "black", 119},
                {"Noctua", "NH-L9a-AM5 chromax.black", 37, 92, 14, 1, "black", 54},
                {"Noctua", "NH-L9i-17xx chromax.black", 37, 92, 14, 1, "black", 54},
                {"be quiet!", "Dark Rock Pro 5", 168, 135, 25, 2, "black", 99},
                {"be quiet!", "Dark Rock 5", 161, 120, 25, 1, "black", 69},
                {"be quiet!", "Pure Rock 3", 155, 120, 25, 1, "black", 44},
                {"be quiet!", "Pure Rock 3 White", 155, 120, 25, 1, "white", 47},
                {"ARCTIC", "Freezer 36", 159, 120, 25, 2, "black", 34},
                {"ARCTIC", "Freezer 36 A-RGB White", 159, 120, 25, 2, "white", 42},
                {"Thermalright", "Peerless Assassin 120 SE", 155, 120, 25, 2, "black", 39},
                {"Thermalright", "Peerless Assassin 120 SE White ARGB", 155, 120, 25, 2, "white", 46},
                {"Thermalright", "Phantom Spirit 120 SE", 154, 120, 25, 2, "black", 42},
                {"DeepCool", "AK400", 155, 120, 25, 1, "black", 34},
                {"DeepCool", "AK620", 160, 120, 25, 2, "black", 59},
                {"DeepCool", "AK620 WH", 160, 120, 25, 2, "white", 64},
        };
        for (Object[] r : air) {
            add("COOLER", (String) r[0], r[0] + " " + r[1] + " CPU Air Cooler", ((Number) r[7]).doubleValue(),
                    "cooler_type", "air", "height_mm", r[2], "fan_size_mm", r[3], "fan_thickness_mm", r[4], "fan_voltage_v", 12,
                    "fan_count", r[5], "color", r[6], "socket_support", List.of("AM4", "AM5", "LGA1700", "LGA1851"));
        }
        Object[][] aio = { // brand, name, radiator, fan size, fan count, color, price
                {"ARCTIC", "Liquid Freezer III Pro 240", 240, 120, 2, "black", 79},
                {"ARCTIC", "Liquid Freezer III Pro 280", 280, 140, 2, "black", 89},
                {"ARCTIC", "Liquid Freezer III Pro 360", 360, 120, 3, "black", 99},
                {"ARCTIC", "Liquid Freezer III Pro 360 A-RGB White", 360, 120, 3, "white", 114},
                {"be quiet!", "Pure Loop 2 240", 240, 120, 2, "black", 99},
                {"be quiet!", "Pure Loop 2 360", 360, 120, 3, "black", 129},
                {"be quiet!", "Silent Loop 3 360", 360, 120, 3, "black", 169},
                {"Corsair", "iCUE LINK TITAN 360 RX RGB", 360, 120, 3, "black", 219},
                {"Corsair", "iCUE LINK TITAN 360 RX RGB White", 360, 120, 3, "white", 229},
                {"Corsair", "NAUTILUS 360 RS ARGB", 360, 120, 3, "black", 119},
                {"NZXT", "Kraken Elite 360 RGB", 360, 120, 3, "black", 299},
                {"NZXT", "Kraken Elite 360 RGB White", 360, 120, 3, "white", 309},
                {"NZXT", "Kraken 240", 240, 120, 2, "black", 129},
                {"Lian Li", "Galahad II Trinity 360", 360, 120, 3, "black", 149},
                {"Lian Li", "Galahad II Trinity 360 White", 360, 120, 3, "white", 159},
                {"DeepCool", "LT720", 360, 120, 3, "black", 129},
        };
        for (Object[] r : aio) {
            add("COOLER", (String) r[0], r[0] + " " + r[1] + " AIO Liquid Cooler", ((Number) r[6]).doubleValue(),
                    "cooler_type", "AIO liquid", "radiator_mm", r[2], "fan_size_mm", r[3], "fan_thickness_mm", 25, "fan_voltage_v", 12,
                    "fan_count", r[4], "color", r[5], "socket_support", List.of("AM4", "AM5", "LGA1700", "LGA1851"));
        }
    }

    // ---------------------------------------------------------------- Fans

    private void fans() {
        Object[][] fans = { // brand, name, size, thickness, voltage, connector, color, rgb, max rpm, pack, price
                {"Noctua", "NF-A12x25 PWM", 120, 25, 12, "4-pin PWM", "brown", false, 2000, 1, 32},
                {"Noctua", "NF-A12x25 PWM chromax.black.swap", 120, 25, 12, "4-pin PWM", "black", false, 2000, 1, 35},
                {"Noctua", "NF-A12x25 G2 PWM", 120, 25, 12, "4-pin PWM", "brown", false, 1800, 1, 39},
                {"Noctua", "NF-A12x25 5V PWM", 120, 25, 5, "4-pin PWM (5V)", "brown", false, 2000, 1, 34},
                {"Noctua", "NF-A12x15 PWM", 120, 15, 12, "4-pin PWM", "brown", false, 1850, 1, 25},
                {"Noctua", "NF-A12x15 PWM chromax.black.swap", 120, 15, 12, "4-pin PWM", "black", false, 1850, 1, 27},
                {"Noctua", "NF-P12 redux-1700 PWM", 120, 25, 12, "4-pin PWM", "grey", false, 1700, 1, 14},
                {"Noctua", "NF-S12A PWM", 120, 25, 12, "4-pin PWM", "brown", false, 1200, 1, 24},
                {"Noctua", "NF-F12 PWM", 120, 25, 12, "4-pin PWM", "brown", false, 1500, 1, 24},
                {"Noctua", "NF-A14 PWM", 140, 25, 12, "4-pin PWM", "brown", false, 1500, 1, 27},
                {"Noctua", "NF-A14x25 G2 PWM", 140, 25, 12, "4-pin PWM", "brown", false, 1500, 1, 42},
                {"Noctua", "NF-P14s redux-1500 PWM", 140, 25, 12, "4-pin PWM", "grey", false, 1500, 1, 16},
                {"Noctua", "NF-A9 PWM", 92, 25, 12, "4-pin PWM", "brown", false, 2000, 1, 22},
                {"Noctua", "NF-A8 PWM", 80, 25, 12, "4-pin PWM", "brown", false, 2200, 1, 20},
                {"Noctua", "NF-A6x25 5V PWM", 60, 25, 5, "4-pin PWM (5V)", "brown", false, 3000, 1, 17},
                {"Noctua", "NF-A4x10 5V", 40, 10, 5, "3-pin", "brown", false, 4500, 1, 14},
                {"Noctua", "NF-A4x10 FLX", 40, 10, 12, "3-pin", "brown", false, 4500, 1, 14},
                {"Noctua", "NF-A4x20 5V PWM", 40, 20, 5, "4-pin PWM (5V)", "brown", false, 5000, 1, 16},
                {"Noctua", "NF-A4x20 PWM", 40, 20, 12, "4-pin PWM", "brown", false, 5000, 1, 16},
                {"ARCTIC", "P12 PWM PST", 120, 25, 12, "4-pin PWM", "black", false, 1800, 1, 7},
                {"ARCTIC", "P12 PWM PST White", 120, 25, 12, "4-pin PWM", "white", false, 1800, 1, 8},
                {"ARCTIC", "P12 PWM PST Value Pack (5 pcs)", 120, 25, 12, "4-pin PWM", "black", false, 1800, 5, 29},
                {"ARCTIC", "P12 Max", 120, 25, 12, "4-pin PWM", "black", false, 3300, 1, 10},
                {"ARCTIC", "P12 Slim PWM PST", 120, 15, 12, "4-pin PWM", "black", false, 2100, 1, 8},
                {"ARCTIC", "P12 PWM PST A-RGB", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 2000, 1, 11},
                {"ARCTIC", "P12 PWM PST A-RGB White", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 2000, 1, 12},
                {"ARCTIC", "P14 PWM PST", 140, 25, 12, "4-pin PWM", "black", false, 1700, 1, 9},
                {"ARCTIC", "P14 PWM PST White", 140, 25, 12, "4-pin PWM", "white", false, 1700, 1, 10},
                {"ARCTIC", "P14 Max", 140, 27, 12, "4-pin PWM", "black", false, 2800, 1, 13},
                {"ARCTIC", "P8 PWM PST", 80, 25, 12, "4-pin PWM", "black", false, 3000, 1, 6},
                {"be quiet!", "Silent Wings 4 120mm PWM", 120, 25, 12, "4-pin PWM", "black", false, 1600, 1, 22},
                {"be quiet!", "Silent Wings 4 140mm PWM", 140, 25, 12, "4-pin PWM", "black", false, 1100, 1, 24},
                {"be quiet!", "Silent Wings Pro 4 120mm", 120, 25, 12, "4-pin PWM", "black", false, 3000, 1, 31},
                {"be quiet!", "Silent Wings Pro 4 140mm", 140, 25, 12, "4-pin PWM", "black", false, 2400, 1, 33},
                {"be quiet!", "Pure Wings 3 120mm PWM", 120, 25, 12, "4-pin PWM", "black", false, 1600, 1, 11},
                {"be quiet!", "Pure Wings 3 140mm PWM", 140, 25, 12, "4-pin PWM", "black", false, 1200, 1, 12},
                {"be quiet!", "Light Wings 120mm PWM", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 1700, 1, 19},
                {"be quiet!", "Light Wings White 120mm PWM", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 1700, 1, 20},
                {"be quiet!", "Light Wings 140mm PWM", 140, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 1300, 1, 21},
                {"be quiet!", "Light Wings White 140mm PWM", 140, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 1300, 1, 22},
                {"Corsair", "RS120", 120, 25, 12, "4-pin PWM", "black", false, 2100, 1, 12},
                {"Corsair", "RS120 White", 120, 25, 12, "4-pin PWM", "white", false, 2100, 1, 13},
                {"Corsair", "RS140", 140, 25, 12, "4-pin PWM", "black", false, 1700, 1, 15},
                {"Corsair", "RS120 ARGB Triple Pack", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 2100, 3, 49},
                {"Corsair", "iCUE LINK RX120 RGB", 120, 25, 12, "iCUE LINK", "black", true, 2100, 1, 29},
                {"Corsair", "iCUE LINK RX120 RGB White", 120, 25, 12, "iCUE LINK", "white", true, 2100, 1, 31},
                {"Corsair", "iCUE LINK RX120 RGB Triple Starter Kit", 120, 25, 12, "iCUE LINK", "black", true, 2100, 3, 109},
                {"Corsair", "AF120 ELITE", 120, 25, 12, "4-pin PWM", "black", false, 2000, 1, 17},
                {"Corsair", "AF120 ELITE White", 120, 25, 12, "4-pin PWM", "white", false, 2000, 1, 18},
                {"Lian Li", "UNI FAN SL-INF 120", 120, 25, 12, "UNI FAN connector", "black", true, 2100, 1, 29},
                {"Lian Li", "UNI FAN SL-INF 120 White", 120, 25, 12, "UNI FAN connector", "white", true, 2100, 1, 31},
                {"Lian Li", "UNI FAN SL-INF 120 Triple Pack", 120, 25, 12, "UNI FAN connector", "black", true, 2100, 3, 89},
                {"Lian Li", "UNI FAN TL 120", 120, 28, 12, "UNI FAN connector", "black", true, 2600, 1, 32},
                {"Lian Li", "UNI FAN TL 120 White", 120, 28, 12, "UNI FAN connector", "white", true, 2600, 1, 34},
                {"Lian Li", "P28 120", 120, 28, 12, "4-pin PWM", "black", false, 3000, 1, 24},
                {"Fractal Design", "Aspect 12 PWM", 120, 25, 12, "4-pin PWM", "black", false, 1200, 1, 11},
                {"Fractal Design", "Aspect 12 PWM White", 120, 25, 12, "4-pin PWM", "white", false, 1200, 1, 12},
                {"Fractal Design", "Aspect 14 PWM", 140, 25, 12, "4-pin PWM", "black", false, 1000, 1, 13},
                {"Fractal Design", "Aspect 12 RGB PWM", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 1200, 1, 16},
                {"Phanteks", "T30-120", 120, 30, 12, "4-pin PWM", "black", false, 2000, 1, 29},
                {"Phanteks", "D30-120 D-RGB", 120, 30, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 2000, 1, 25},
                {"Phanteks", "D30-120 D-RGB White", 120, 30, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 2000, 1, 26},
                {"Thermalright", "TL-C12C", 120, 25, 12, "4-pin PWM", "black", false, 1550, 1, 5},
                {"Thermalright", "TL-C12CW-S", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 1550, 1, 7},
                {"Scythe", "Kaze Flex II 120 PWM", 120, 25, 12, "4-pin PWM", "black", false, 1800, 1, 10},
                {"Scythe", "Kaze Flex 120 Slim PWM", 120, 17, 12, "4-pin PWM", "black", false, 1800, 1, 11},
                {"Cooler Master", "MasterFan MF120 Halo2", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 1900, 1, 15},
                {"Cooler Master", "MasterFan MF120 Halo2 White", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "white", true, 1900, 1, 16},
                {"Cooler Master", "SickleFlow 120 ARGB", 120, 25, 12, "4-pin PWM + 3-pin 5V ARGB", "black", true, 1800, 1, 8},
        };
        for (Object[] f : fans) {
            String size = f[2] + " mm x " + f[3] + " mm";
            add("FAN", (String) f[0], f[0] + " " + f[1] + " Case Fan (" + size + ", " + f[4] + "V)", ((Number) f[10]).doubleValue(),
                    "size_mm", f[2], "thickness_mm", f[3], "voltage_v", f[4], "connector", f[5], "color", f[6], "rgb", f[7],
                    "max_rpm", f[8], "pack_size", f[9]);
        }
    }

    // ---------------------------------------------------------------- Cases

    private void cases() {
        Object[][] cases = { // brand, model, form factor, mobo support, included fans (size, count), gpu max, price, colors
                {"Fractal Design", "North", "ATX mid tower", "ATX", 140, 2, 355, 139, new String[]{"Charcoal Black", "Chalk White"}},
                {"Fractal Design", "North XL", "ATX full tower", "E-ATX", 140, 3, 413, 179, new String[]{"Charcoal Black", "Chalk White"}},
                {"Fractal Design", "Meshify 2 Compact", "ATX mid tower", "ATX", 140, 3, 360, 119, new String[]{"Black", "White", "Light Tint"}},
                {"Fractal Design", "Pop Air", "ATX mid tower", "ATX", 120, 3, 405, 84, new String[]{"Black", "White"}},
                {"Fractal Design", "Torrent", "ATX mid tower", "E-ATX", 180, 2, 461, 199, new String[]{"Black", "White"}},
                {"Fractal Design", "Terra", "Mini-ITX", "Mini-ITX", 0, 0, 322, 179, new String[]{"Jade", "Graphite", "Silver"}},
                {"Fractal Design", "Ridge", "Mini-ITX", "Mini-ITX", 0, 0, 335, 109, new String[]{"Black", "White"}},
                {"NZXT", "H5 Flow (2024)", "ATX mid tower", "ATX", 120, 2, 365, 94, new String[]{"Black", "White"}},
                {"NZXT", "H6 Flow", "ATX mid tower", "ATX", 120, 3, 365, 119, new String[]{"Black", "White"}},
                {"NZXT", "H7 Flow (2024)", "ATX mid tower", "E-ATX", 140, 2, 400, 139, new String[]{"Black", "White"}},
                {"NZXT", "H9 Flow (2025)", "ATX mid tower", "E-ATX", 120, 4, 435, 179, new String[]{"Black", "White"}},
                {"NZXT", "H9 Elite", "ATX mid tower", "ATX", 120, 4, 435, 229, new String[]{"Black", "White"}},
                {"Lian Li", "O11 Dynamic EVO", "ATX mid tower", "E-ATX", 0, 0, 426, 159, new String[]{"Black", "White"}},
                {"Lian Li", "O11 Dynamic EVO RGB", "ATX mid tower", "E-ATX", 120, 3, 426, 189, new String[]{"Black", "White"}},
                {"Lian Li", "O11 Vision", "ATX mid tower", "ATX", 0, 0, 455, 149, new String[]{"Black", "White", "Chrome"}},
                {"Lian Li", "LANCOOL 216", "ATX mid tower", "E-ATX", 160, 2, 392, 99, new String[]{"Black", "White"}},
                {"Lian Li", "LANCOOL 207", "ATX mid tower", "ATX", 140, 4, 375, 89, new String[]{"Black", "White"}},
                {"Lian Li", "A3-mATX", "Micro-ATX tower", "Micro-ATX", 0, 0, 415, 79, new String[]{"Black", "White", "Wood"}},
                {"Corsair", "4000D Airflow", "ATX mid tower", "ATX", 120, 2, 360, 94, new String[]{"Black", "White"}},
                {"Corsair", "FRAME 4000D RS ARGB", "ATX mid tower", "E-ATX", 120, 3, 430, 129, new String[]{"Black", "White"}},
                {"Corsair", "3500X", "ATX mid tower", "ATX", 0, 0, 410, 89, new String[]{"Black", "White"}},
                {"Corsair", "5000D Airflow", "ATX mid tower", "E-ATX", 120, 2, 420, 149, new String[]{"Black", "White"}},
                {"Corsair", "6500X", "ATX mid tower", "E-ATX", 0, 0, 400, 199, new String[]{"Black", "White"}},
                {"be quiet!", "Pure Base 500DX", "ATX mid tower", "ATX", 140, 3, 369, 109, new String[]{"Black", "White"}},
                {"be quiet!", "Pure Base 501 Airflow", "ATX mid tower", "ATX", 140, 2, 380, 99, new String[]{"Black", "White"}},
                {"be quiet!", "Shadow Base 800 FX", "ATX mid tower", "E-ATX", 140, 4, 450, 199, new String[]{"Black", "White"}},
                {"be quiet!", "Light Base 900 DX", "ATX full tower", "E-ATX", 140, 4, 470, 249, new String[]{"Black", "White"}},
                {"Phanteks", "NV7", "ATX full tower", "E-ATX", 0, 0, 450, 199, new String[]{"Black", "White"}},
                {"Phanteks", "XT PRO Ultra", "ATX mid tower", "E-ATX", 120, 4, 415, 99, new String[]{"Black", "White"}},
                {"Phanteks", "Evolv X2", "ATX mid tower", "E-ATX", 0, 0, 435, 179, new String[]{"Black"}},
                {"Cooler Master", "MasterBox TD500 Mesh V2", "ATX mid tower", "ATX", 120, 3, 410, 99, new String[]{"Black", "White"}},
                {"Jonsbo", "D41 Mesh", "ATX mid tower", "ATX", 0, 0, 400, 79, new String[]{"Black", "White"}},
                {"Montech", "AIR 903 MAX", "ATX mid tower", "E-ATX", 140, 4, 400, 89, new String[]{"Black", "White"}},
                {"Montech", "KING 95 PRO", "ATX mid tower", "ATX", 120, 6, 420, 149, new String[]{"Black", "White"}},
                {"HYTE", "Y60", "ATX mid tower", "ATX", 120, 3, 375, 199, new String[]{"Black", "Snow White", "Red"}},
                {"HYTE", "Y70", "ATX mid tower", "ATX", 0, 0, 422, 239, new String[]{"Black", "Snow White"}},
        };
        for (Object[] c : cases) {
            for (String colorName : (String[]) c[8]) {
                String color = colorName.toLowerCase().contains("white") ? "white"
                        : colorName.toLowerCase().contains("black") ? "black" : colorName.toLowerCase();
                int fanSize = (int) c[4];
                int fanCount = (int) c[5];
                double price = ((Number) c[7]).doubleValue() + ("white".equals(color) ? 10 : 0);
                Map<String, Object> attrs = map("color", color, "color_name", colorName, "form_factor", c[2],
                        "max_motherboard", c[3], "max_gpu_length_mm", c[6], "side_panel", "tempered glass",
                        "included_fans", fanCount == 0 ? "none" : fanCount + "x " + fanSize + " mm");
                if (fanCount > 0) {
                    attrs.put("fan_size_mm", fanSize);
                    attrs.put("fan_thickness_mm", 25);
                    attrs.put("fan_voltage_v", 12);
                    attrs.put("fan_count", fanCount);
                }
                items.add(new Item("CASE", (String) c[0], c[0] + " " + c[1] + " " + colorName + " " + c[2] + " Case", price, attrs));
            }
        }
    }

    // ---------------------------------------------------------------- Peripherals

    private void monitors() {
        Object[][] mons = { // brand, model, size, resolution, refresh, panel, color, price
                {"Dell", "S2725DS", 27, "2560x1440", 100, "IPS", "silver", 199},
                {"Dell", "S2721DGF", 27, "2560x1440", 165, "IPS", "black", 279},
                {"Dell", "P2425H", 24, "1920x1080", 100, "IPS", "black", 169},
                {"Dell", "U2724D UltraSharp", 27, "2560x1440", 120, "IPS", "silver", 449},
                {"Alienware", "AW2725DF", 27, "2560x1440", 360, "QD-OLED", "black", 799},
                {"Alienware", "AW3423DWF", 34, "3440x1440", 165, "QD-OLED", "black", 799},
                {"LG", "UltraGear 27GR95QE-B", 27, "2560x1440", 240, "OLED", "black", 699},
                {"LG", "UltraGear 27GS95QE-B", 27, "2560x1440", 240, "OLED", "black", 799},
                {"LG", "UltraGear 32GS95UE-B", 32, "3840x2160", 240, "OLED", "black", 1199},
                {"LG", "UltraGear 27GS75Q-B", 27, "2560x1440", 180, "IPS", "black", 249},
                {"LG", "27UP850N-W", 27, "3840x2160", 60, "IPS", "white", 399},
                {"LG", "24MR400-B", 24, "1920x1080", 100, "IPS", "black", 99},
                {"Samsung", "Odyssey G5 S27CG552", 27, "2560x1440", 165, "VA", "black", 249},
                {"Samsung", "Odyssey OLED G6 S27DG602", 27, "2560x1440", 360, "QD-OLED", "silver", 849},
                {"Samsung", "Odyssey G7 S32BG750", 32, "2560x1440", 240, "VA", "black", 549},
                {"Samsung", "Odyssey Neo G8 S32BG850", 32, "3840x2160", 240, "VA Mini-LED", "white", 999},
                {"Samsung", "ViewFinity S8 S27B800", 27, "3840x2160", 60, "IPS", "black", 379},
                {"ASUS", "ROG Swift OLED PG27AQDM", 27, "2560x1440", 240, "OLED", "black", 799},
                {"ASUS", "ROG Swift OLED PG32UCDM", 32, "3840x2160", 240, "QD-OLED", "black", 1299},
                {"ASUS", "TUF Gaming VG27AQ3A", 27, "2560x1440", 180, "IPS", "black", 229},
                {"ASUS", "ProArt PA278CV", 27, "2560x1440", 75, "IPS", "black", 349},
                {"ASUS", "VA24EHF", 24, "1920x1080", 100, "IPS", "black", 99},
                {"MSI", "MAG 271QPX QD-OLED E2", 27, "2560x1440", 240, "QD-OLED", "black", 649},
                {"MSI", "MAG 274QRF QD E2", 27, "2560x1440", 180, "IPS", "black", 279},
                {"MSI", "MPG 321URX QD-OLED", 32, "3840x2160", 240, "QD-OLED", "black", 1099},
                {"AOC", "24G4X", 24, "1920x1080", 180, "IPS", "black", 129},
                {"AOC", "Q27G3XMN", 27, "2560x1440", 180, "VA Mini-LED", "black", 299},
                {"AOC", "27G2SPU", 27, "1920x1080", 165, "IPS", "black", 169},
                {"BenQ", "MOBIUZ EX2710Q", 27, "2560x1440", 165, "IPS", "grey", 349},
                {"BenQ", "ZOWIE XL2546K", 25, "1920x1080", 240, "TN", "grey", 449},
                {"BenQ", "PD2705U", 27, "3840x2160", 60, "IPS", "grey", 449},
                {"Gigabyte", "M27Q (rev. 2.0)", 27, "2560x1440", 170, "IPS", "black", 259},
                {"Gigabyte", "AORUS FO27Q3", 27, "2560x1440", 360, "QD-OLED", "black", 749},
                {"iiyama", "G-Master GB2770QSU-B5 Red Eagle", 27, "2560x1440", 165, "IPS", "black", 259},
                {"Philips", "Evnia 27M2N3500NL", 27, "2560x1440", 180, "VA", "black", 199},
                {"Philips", "27E1N1300AE", 27, "1920x1080", 100, "IPS", "black", 119},
                {"Dell", "S3425DW", 34, "3440x1440", 120, "VA", "grey", 399},
                {"LG", "UltraGear 34GS95QE-B", 34, "3440x1440", 240, "OLED", "black", 999},
                {"LG", "UltraWide 34WQ75C-B", 34, "3440x1440", 60, "IPS", "black", 429},
                {"Samsung", "Odyssey G3 S24DG302", 24, "1920x1080", 180, "VA", "black", 139},
                {"ASUS", "ROG Strix XG27ACS", 27, "2560x1440", 180, "IPS", "black", 299},
                {"ASUS", "ZenScreen MB16AHG Portable", 16, "1920x1080", 144, "IPS", "black", 249},
                {"MSI", "MAG 274UPF E2", 27, "3840x2160", 160, "IPS", "black", 449},
                {"AOC", "U27B3AF", 27, "3840x2160", 60, "IPS", "black", 249},
                {"BenQ", "GW2790", 27, "1920x1080", 100, "IPS", "black", 139},
        };
        for (Object[] m : mons) {
            add("MONITOR", (String) m[0], m[0] + " " + m[1] + " " + m[2] + "\" " + m[5] + " Monitor", ((Number) m[7]).doubleValue(),
                    "size_inch", m[2], "resolution", m[3], "refresh_hz", m[4], "panel", m[5], "color", m[6]);
        }
    }

    private void keyboards() {
        Object[][] kbs = { // brand, model, layout size, switch, wireless, colors, price
                {"Logitech", "G915 X LIGHTSPEED TKL", "TKL", "GL Tactile", true, new String[]{"Black", "White"}, 229},
                {"Logitech", "G PRO X TKL LIGHTSPEED", "TKL", "GX Brown Tactile", true, new String[]{"Black", "White", "Magenta"}, 199},
                {"Logitech", "G213 Prodigy", "full size", "membrane", false, new String[]{"Black"}, 49},
                {"Logitech", "MX Keys S", "full size", "scissor", true, new String[]{"Graphite", "Pale Grey"}, 119},
                {"Razer", "BlackWidow V4", "full size", "Razer Green", false, new String[]{"Black"}, 169},
                {"Razer", "Huntsman V3 Pro TKL", "TKL", "Razer Analog Optical", false, new String[]{"Black", "White"}, 229},
                {"Razer", "DeathStalker V2 Pro", "full size", "Low-profile optical", true, new String[]{"Black"}, 199},
                {"Corsair", "K70 RGB PRO", "full size", "Cherry MX Red", false, new String[]{"Black"}, 159},
                {"Corsair", "K65 PLUS WIRELESS", "75%", "Corsair MLX Red", true, new String[]{"Black", "White"}, 159},
                {"Corsair", "K100 RGB", "full size", "Corsair OPX", false, new String[]{"Black"}, 229},
                {"SteelSeries", "Apex Pro TKL (2023)", "TKL", "OmniPoint 2.0", false, new String[]{"Black", "White"}, 219},
                {"SteelSeries", "Apex 3", "full size", "membrane", false, new String[]{"Black"}, 59},
                {"Keychron", "K2 Pro", "75%", "Gateron Brown", true, new String[]{"Black"}, 109},
                {"Keychron", "Q1 Max", "75%", "Gateron Jupiter Banana", true, new String[]{"Carbon Black", "Shell White"}, 219},
                {"Keychron", "V1 Max", "75%", "Gateron Jupiter Brown", true, new String[]{"Frosted Black", "Shell White"}, 109},
                {"Ducky", "One 3 TKL", "TKL", "Cherry MX Brown", false, new String[]{"Classic", "Pure White", "Mist Grey"}, 129},
                {"HyperX", "Alloy Origins Core", "TKL", "HyperX Red", false, new String[]{"Black"}, 89},
                {"Cherry", "KC 1000", "full size", "membrane", false, new String[]{"Black"}, 19},
                {"Cherry", "MX BOARD 3.0 S", "full size", "Cherry MX Brown", false, new String[]{"Black", "White"}, 89},
                {"Logitech", "K120", "full size", "membrane", false, new String[]{"Black"}, 14},
                {"Logitech", "MK270 Wireless Combo", "full size", "membrane", true, new String[]{"Black"}, 34},
                {"Logitech", "MK295 Silent Wireless Combo", "full size", "membrane", true, new String[]{"Graphite", "Off-White"}, 39},
                {"Logitech", "Signature Slim K950", "full size", "scissor", true, new String[]{"Graphite", "Off-White"}, 59},
        };
        String[][] layouts = {{"US", "US layout"}, {"DE", "German QWERTZ layout"}, {"UK", "UK layout"}, {"Nordic", "Nordic layout"}};
        for (Object[] k : kbs) {
            for (String colorName : (String[]) k[5]) {
                String color = simpleColor(colorName);
                for (String[] layout : layouts) {
                    add("KEYBOARD", (String) k[0], k[0] + " " + k[1] + " Keyboard " + colorName + " (" + layout[1] + ")", ((Number) k[6]).doubleValue(),
                            "layout_size", k[2], "switches", k[3], "wireless", k[4], "color", color, "color_name", colorName, "key_layout", layout[0]);
                }
            }
        }
    }

    private void mice() {
        Object[][] mice = { // brand, model, wireless, weight g, dpi, colors, price
                {"Logitech", "G PRO X SUPERLIGHT 2", true, 60, 32000, new String[]{"Black", "White", "Magenta"}, 149},
                {"Logitech", "G502 X PLUS", true, 106, 25600, new String[]{"Black", "White"}, 159},
                {"Logitech", "G305 LIGHTSPEED", true, 99, 12000, new String[]{"Black", "White", "Lilac"}, 39},
                {"Logitech", "G203 LIGHTSYNC", false, 85, 8000, new String[]{"Black", "White"}, 24},
                {"Logitech", "MX Master 3S", true, 141, 8000, new String[]{"Graphite", "Pale Grey"}, 99},
                {"Razer", "DeathAdder V3 Pro", true, 63, 30000, new String[]{"Black", "White"}, 149},
                {"Razer", "Viper V3 Pro", true, 54, 35000, new String[]{"Black", "White"}, 169},
                {"Razer", "Basilisk V3", false, 101, 26000, new String[]{"Black"}, 59},
                {"SteelSeries", "Aerox 3 Wireless", true, 68, 18000, new String[]{"Onyx", "Snow"}, 89},
                {"ZOWIE", "EC2-C", false, 73, 3200, new String[]{"Black"}, 69},
                {"Glorious", "Model O 2 Wireless", true, 68, 26000, new String[]{"Matte Black", "Matte White"}, 99},
                {"Corsair", "M75 WIRELESS", true, 89, 26000, new String[]{"Black", "White"}, 129},
                {"Pulsar", "X2 V2", true, 52, 26000, new String[]{"Black", "White"}, 99},
                {"Endgame Gear", "OP1 8k", false, 50, 26000, new String[]{"Black", "White"}, 59},
        };
        for (Object[] m : mice) {
            for (String colorName : (String[]) m[5]) {
                add("MOUSE", (String) m[0], m[0] + " " + m[1] + " Mouse " + colorName, ((Number) m[6]).doubleValue(),
                        "wireless", m[2], "weight_g", m[3], "max_dpi", m[4], "color", simpleColor(colorName), "color_name", colorName);
            }
        }
    }

    private void headsets() {
        Object[][] hs = {
                {"HyperX", "Cloud III", false, new String[]{"Black", "Black/Red"}, 89},
                {"HyperX", "Cloud Alpha Wireless", true, new String[]{"Black/Red"}, 179},
                {"SteelSeries", "Arctis Nova 7 Wireless", true, new String[]{"Black", "White"}, 179},
                {"SteelSeries", "Arctis Nova Pro Wireless", true, new String[]{"Black", "White"}, 349},
                {"SteelSeries", "Arctis Nova 1", false, new String[]{"Black"}, 59},
                {"Logitech", "G PRO X 2 LIGHTSPEED", true, new String[]{"Black", "White"}, 249},
                {"Logitech", "G435 LIGHTSPEED", true, new String[]{"Black", "White", "Lilac"}, 69},
                {"Razer", "BlackShark V2 Pro (2023)", true, new String[]{"Black", "White"}, 199},
                {"Razer", "Kraken V4", true, new String[]{"Black"}, 179},
                {"Corsair", "HS80 RGB WIRELESS", true, new String[]{"Carbon", "White"}, 149},
                {"Corsair", "VIRTUOSO MAX WIRELESS", true, new String[]{"Carbon"}, 299},
                {"beyerdynamic", "MMX 300 PRO", false, new String[]{"Black"}, 299},
        };
        for (Object[] h : hs) {
            for (String colorName : (String[]) h[3]) {
                add("HEADSET", (String) h[0], h[0] + " " + h[1] + " Headset " + colorName, ((Number) h[4]).doubleValue(),
                        "wireless", h[2], "color", simpleColor(colorName), "color_name", colorName);
            }
        }
    }

    private void mousepads() {
        Object[][] pads = { // brand, model, size, dimensions, price
                {"SteelSeries", "QcK Heavy", "M", "320x270 mm", 19}, {"SteelSeries", "QcK Heavy", "L", "450x400 mm", 29},
                {"SteelSeries", "QcK Heavy", "XXL", "900x400 mm", 39}, {"SteelSeries", "QcK", "M", "320x270 mm", 12},
                {"Logitech", "G640", "L", "460x400 mm", 34}, {"Logitech", "G240", "M", "340x280 mm", 19},
                {"Logitech", "G840 XL", "XL", "900x400 mm", 44},
                {"Razer", "Gigantus V2", "M", "360x275 mm", 14}, {"Razer", "Gigantus V2", "L", "450x400 mm", 19},
                {"Razer", "Gigantus V2", "XXL", "940x410 mm", 29}, {"Razer", "Strider", "L", "450x400 mm", 39},
                {"Corsair", "MM300 PRO", "Extended", "930x300 mm", 34}, {"Corsair", "MM700 RGB", "Extended", "930x400 mm", 59},
                {"Glorious", "Padded Mouse Pad", "XL Extended", "914x279 mm", 24},
                {"Artisan", "NINJA FX ZERO", "L", "490x420 mm", 59},
        };
        for (Object[] p : pads) {
            add("MOUSEPAD", (String) p[0], p[0] + " " + p[1] + " Mouse Pad Size " + p[2] + " (" + p[3] + ")", ((Number) p[4]).doubleValue(),
                    "size", p[2], "dimensions", p[3], "color", "black");
        }
    }

    private void webcamsAndSpeakers() {
        add("WEBCAM", "Logitech", "Logitech C920s Pro HD Webcam", 69, "resolution", "1080p", "fps", 30, "type", "webcam");
        add("WEBCAM", "Logitech", "Logitech C922 Pro Stream Webcam", 89, "resolution", "1080p", "fps", 60, "type", "webcam");
        add("WEBCAM", "Logitech", "Logitech Brio 4K Webcam", 179, "resolution", "4K", "fps", 30, "type", "webcam");
        add("WEBCAM", "Logitech", "Logitech MX Brio Webcam Graphite", 199, "resolution", "4K", "fps", 30, "type", "webcam");
        add("WEBCAM", "Razer", "Razer Kiyo Pro Webcam", 129, "resolution", "1080p", "fps", 60, "type", "webcam");
        add("WEBCAM", "Elgato", "Elgato Facecam MK.2 Webcam", 149, "resolution", "1080p", "fps", 60, "type", "webcam");
        add("WEBCAM", "Elgato", "Elgato Wave:3 USB Microphone Black", 159, "type", "microphone", "color", "black");
        add("WEBCAM", "Rode", "Rode NT-USB Mini Microphone", 109, "type", "microphone", "color", "black");
        add("WEBCAM", "HyperX", "HyperX QuadCast S USB Microphone", 149, "type", "microphone", "color", "black");
        add("WEBCAM", "Logitech", "Logitech Z407 Bluetooth Speakers with Subwoofer", 99, "type", "speakers", "color", "black");
        add("WEBCAM", "Logitech", "Logitech Z207 Bluetooth Speakers Black", 49, "type", "speakers", "color", "black");
        add("WEBCAM", "Creative", "Creative Pebble V3 Speakers Black", 39, "type", "speakers", "color", "black");
        add("WEBCAM", "Creative", "Creative Pebble V3 Speakers White", 39, "type", "speakers", "color", "white");
        add("WEBCAM", "Edifier", "Edifier R1280DB Bookshelf Speakers", 129, "type", "speakers", "color", "brown");
        add("WEBCAM", "Razer", "Razer Leviathan V2 X Soundbar", 99, "type", "speakers", "color", "black");
    }

    private void externalStorage() {
        for (String color : new String[]{"Black", "Blue", "Beige"}) {
            for (int gb : new int[]{1000, 2000, 4000}) {
                add("EXTSTORAGE", "Samsung", "Samsung Portable SSD T7 Shield " + tb(gb) + " " + color, 70 * Math.max(1, gb / 1000.0 * 0.8) + 19,
                        "type", "portable SSD", "capacity_gb", gb, "interface", "USB 3.2 Gen 2", "color", color.toLowerCase());
            }
        }
        for (int gb : new int[]{1000, 2000, 4000}) {
            add("EXTSTORAGE", "SanDisk", "SanDisk Extreme Portable SSD V2 " + tb(gb), 65 * Math.max(1, gb / 1000.0 * 0.8) + 25,
                    "type", "portable SSD", "capacity_gb", gb, "interface", "USB 3.2 Gen 2", "color", "black");
            add("EXTSTORAGE", "Crucial", "Crucial X9 Pro Portable SSD " + tb(gb), 62 * Math.max(1, gb / 1000.0 * 0.8) + 20,
                    "type", "portable SSD", "capacity_gb", gb, "interface", "USB 3.2 Gen 2", "color", "grey");
            add("EXTSTORAGE", "WD", "WD Elements Desktop External Hard Drive " + (gb * 4 / 1000) + "TB", 25 * gb * 4 / 1000.0 + 30,
                    "type", "external HDD", "capacity_gb", gb * 4, "interface", "USB 3.0", "color", "black");
        }
        for (int gb : new int[]{64, 128, 256}) {
            add("EXTSTORAGE", "SanDisk", "SanDisk Ultra Flair USB 3.0 Flash Drive " + gb + "GB", 6 + gb * 0.07,
                    "type", "USB flash drive", "capacity_gb", gb, "interface", "USB 3.0", "color", "silver");
            add("EXTSTORAGE", "Samsung", "Samsung BAR Plus USB 3.1 Flash Drive " + gb + "GB Champagne Silver", 8 + gb * 0.08,
                    "type", "USB flash drive", "capacity_gb", gb, "interface", "USB 3.1", "color", "silver");
            add("EXTSTORAGE", "Kingston", "Kingston DataTraveler Exodia M " + gb + "GB", 5 + gb * 0.06,
                    "type", "USB flash drive", "capacity_gb", gb, "interface", "USB 3.2 Gen 1", "color", "black");
        }
        for (int gb : new int[]{128, 256, 512, 1000}) {
            add("EXTSTORAGE", "SanDisk", "SanDisk Extreme microSDXC " + tb(gb) + " A2 V30 with Adapter", 12 + gb * 0.11,
                    "type", "memory card", "card_type", "microSD", "capacity_gb", gb, "color", "red");
            add("EXTSTORAGE", "Samsung", "Samsung PRO Plus microSDXC " + tb(gb) + " with Adapter", 11 + gb * 0.1,
                    "type", "memory card", "card_type", "microSD", "capacity_gb", gb, "color", "blue");
        }
        for (int gb : new int[]{64, 128, 256}) {
            add("EXTSTORAGE", "SanDisk", "SanDisk Extreme PRO SDXC " + gb + "GB UHS-I", 14 + gb * 0.12,
                    "type", "memory card", "card_type", "SD", "capacity_gb", gb, "color", "black");
        }
    }

    private void networking() {
        Object[][] net = { // brand, name, type, price
                {"TP-Link", "Archer AX55 AX3000 Wi-Fi 6 Router", "router", 79},
                {"TP-Link", "Archer BE550 BE9300 Wi-Fi 7 Router", "router", 249},
                {"TP-Link", "Deco X50 AX3000 Mesh Wi-Fi (3-pack)", "mesh system", 229},
                {"ASUS", "RT-AX58U V2 AX3000 Router", "router", 129},
                {"ASUS", "RT-BE88U Wi-Fi 7 Router", "router", 349},
                {"Netgear", "Nighthawk RAX50 AX5400 Router", "router", 179},
                {"TP-Link", "Archer TXE75E AXE5400 PCIe Wi-Fi 6E Card", "wifi card", 49},
                {"TP-Link", "Archer TBE550E BE9300 PCIe Wi-Fi 7 Card", "wifi card", 79},
                {"ASUS", "PCE-AXE59BT Wi-Fi 6E PCIe Card", "wifi card", 59},
                {"Intel", "Wi-Fi 6E AX210 M.2 Module", "wifi card", 24},
                {"TP-Link", "Archer TX20U AX1800 USB Wi-Fi Adapter", "usb adapter", 34},
                {"TP-Link", "TL-SG105 5-Port Gigabit Switch", "switch", 17},
                {"TP-Link", "TL-SG108 8-Port Gigabit Switch", "switch", 22},
                {"TP-Link", "TL-SG108-M2 8-Port 2.5G Switch", "switch", 119},
                {"Netgear", "GS308 8-Port Gigabit Switch", "switch", 24},
                {"Netgear", "GS305E 5-Port Smart Managed Plus Switch", "switch", 29},
                {"UGREEN", "USB-C to 2.5G Ethernet Adapter", "usb adapter", 24},
                {"TP-Link", "TX201 2.5G PCIe Network Card", "network card", 24},
                {"Synology", "DiskStation DS224+ 2-Bay NAS", "NAS", 349},
                {"Synology", "DiskStation DS423+ 4-Bay NAS", "NAS", 559},
                {"Synology", "DiskStation DS923+ 4-Bay NAS", "NAS", 629},
                {"QNAP", "TS-264 2-Bay NAS", "NAS", 359},
                {"QNAP", "TS-464 4-Bay NAS", "NAS", 549},
                {"UGREEN", "NASync DXP4800 Plus 4-Bay NAS", "NAS", 649},
        };
        for (Object[] n : net) {
            add("NETWORK", (String) n[0], n[0] + " " + n[1], ((Number) n[3]).doubleValue(), "type", n[2]);
        }
    }

    private void cables() {
        for (String brand : new String[]{"Delock", "goobay"}) {
            for (double len : new double[]{0.5, 1, 2, 3, 5, 10}) {
                for (String color : new String[]{"grey", "blue"}) {
                    add("CABLE", brand, brand + " Cat.6A S/FTP Patch Cable " + fmtLen(len) + " " + capitalize(color), 3 + len * 0.9,
                            "type", "network cable", "standard", "Cat.6A", "length_m", len, "color", color);
                }
            }
        }
        for (String brand : new String[]{"UGREEN", "Club3D"}) {
            for (double len : new double[]{1, 2, 3, 5}) {
                add("CABLE", brand, brand + " HDMI 2.1 Ultra High Speed Cable 8K " + fmtLen(len), 8 + len * 2.5,
                        "type", "video cable", "standard", "HDMI 2.1", "length_m", len, "color", "black");
                add("CABLE", brand, brand + " DisplayPort 1.4 Cable 8K " + fmtLen(len), 9 + len * 2.5,
                        "type", "video cable", "standard", "DisplayPort 1.4", "length_m", len, "color", "black");
            }
            for (double len : new double[]{1, 2}) {
                add("CABLE", brand, brand + " DisplayPort 2.1 UHBR20 Cable " + fmtLen(len), 19 + len * 4,
                        "type", "video cable", "standard", "DisplayPort 2.1", "length_m", len, "color", "black");
            }
        }
        for (String brand : new String[]{"Anker", "UGREEN"}) {
            for (double len : new double[]{1, 2}) {
                add("CABLE", brand, brand + " USB-C to USB-C Cable 100W " + fmtLen(len), 9 + len * 3,
                        "type", "usb cable", "standard", "USB-C 100W", "length_m", len, "color", "black");
                add("CABLE", brand, brand + " USB-A to USB-C Cable " + fmtLen(len), 6 + len * 2,
                        "type", "usb cable", "standard", "USB 3.2", "length_m", len, "color", "black");
            }
        }
        add("CABLE", "UGREEN", "UGREEN USB-C to HDMI 2.1 Adapter", 19, "type", "adapter");
        add("CABLE", "UGREEN", "UGREEN USB-C Hub 7-in-1", 39, "type", "adapter");
        add("CABLE", "Anker", "Anker 341 USB-C Hub 7-in-1", 34, "type", "adapter");
        add("CABLE", "Delock", "Delock SATA III Cable 50 cm (2-pack)", 6, "type", "internal cable", "length_m", 0.5);
        add("CABLE", "Delock", "Delock Molex to 2x SATA Power Adapter", 5, "type", "internal cable");
        add("CABLE", "Noctua", "Noctua NA-SYC1 Y-Splitter Cable 4-pin PWM", 7, "type", "fan cable");
        add("CABLE", "Noctua", "Noctua NA-SEC1 Fan Extension Cable 30 cm", 6, "type", "fan cable", "length_m", 0.3);
        add("CABLE", "ARCTIC", "ARCTIC 4-pin PWM Fan Splitter Cable (4-way)", 5, "type", "fan cable");
        for (String color : new String[]{"Black", "White"}) {
            add("CABLE", "CableMod", "CableMod PRO ModMesh 12V-2x6 Cable " + color, 29, "type", "psu cable", "color", color.toLowerCase());
            add("CABLE", "CableMod", "CableMod PRO ModMesh 24-pin ATX Extension " + color, 29, "type", "psu cable", "color", color.toLowerCase());
            add("CABLE", "Lian Li", "Lian Li Strimer Plus V2 24-pin " + color, 59, "type", "psu cable", "color", color.toLowerCase(), "rgb", true);
        }
    }

    private void accessories() {
        add("ACCESSORY", "ARCTIC", "ARCTIC MX-6 Thermal Paste 4 g", 7, "type", "thermal paste", "weight_g", 4);
        add("ACCESSORY", "ARCTIC", "ARCTIC MX-6 Thermal Paste 8 g", 10, "type", "thermal paste", "weight_g", 8);
        add("ACCESSORY", "Noctua", "Noctua NT-H2 Thermal Paste 3.5 g", 12, "type", "thermal paste", "weight_g", 3.5);
        add("ACCESSORY", "Noctua", "Noctua NT-H2 Thermal Paste 10 g", 24, "type", "thermal paste", "weight_g", 10);
        add("ACCESSORY", "Thermal Grizzly", "Thermal Grizzly Kryonaut Extreme 2 g", 14, "type", "thermal paste", "weight_g", 2);
        add("ACCESSORY", "Thermal Grizzly", "Thermal Grizzly Kryonaut 5.55 g", 19, "type", "thermal paste", "weight_g", 5.55);
        add("ACCESSORY", "Thermal Grizzly", "Thermal Grizzly KryoSheet 33x33 mm", 24, "type", "thermal pad");
        add("ACCESSORY", "Thermalright", "Thermalright AM5 Secure Frame", 12, "type", "contact frame", "socket", "AM5");
        add("ACCESSORY", "Thermalright", "Thermalright LGA1700-BCF Contact Frame", 11, "type", "contact frame", "socket", "LGA1700");
        add("ACCESSORY", "ARCTIC", "ARCTIC Case Fan Hub (10 fans)", 9, "type", "fan hub");
        add("ACCESSORY", "Noctua", "Noctua NA-FH1 8-Channel Fan Hub", 39, "type", "fan hub");
        add("ACCESSORY", "Corsair", "Corsair iCUE LINK System Hub", 59, "type", "fan/RGB controller");
        add("ACCESSORY", "Corsair", "Corsair iCUE Commander CORE XT", 69, "type", "fan/RGB controller");
        add("ACCESSORY", "Noctua", "Noctua NA-HC1 chromax.black Heatsink Cover", 19, "type", "cooler accessory", "color", "black");
        add("ACCESSORY", "Noctua", "Noctua NA-SAVP1 Anti-Vibration Pads (16 pcs)", 9, "type", "fan accessory");
        add("ACCESSORY", "Cooler Master", "Cooler Master ARGB GPU Support Bracket", 29, "type", "gpu support", "color", "black");
        add("ACCESSORY", "Cooler Master", "Cooler Master ARGB GPU Support Bracket White", 32, "type", "gpu support", "color", "white");
        add("ACCESSORY", "Lian Li", "Lian Li O11 Dynamic EVO Vertical GPU Kit (PCIe 4.0)", 59, "type", "vertical gpu kit");
        add("ACCESSORY", "Wera", "Wera Kraftform Kompakt 20 Tool Set", 34, "type", "tools");
        add("ACCESSORY", "iFixit", "iFixit Mako Driver Kit 64 Bit", 39, "type", "tools");
        add("ACCESSORY", "iFixit", "iFixit Anti-Static Wrist Strap", 9, "type", "tools");
        add("ACCESSORY", "Kontakt Chemie", "Kontakt Chemie Compressed Air Spray 400 ml", 9, "type", "cleaning");
        add("ACCESSORY", "Isopropanol", "Isopropyl Alcohol 99.9% 500 ml", 7, "type", "cleaning");
        add("ACCESSORY", "Corsair", "Corsair Premium Sleeved PSU Cable Kit Type 5 Black", 99, "type", "psu cable kit", "color", "black");
        add("ACCESSORY", "Corsair", "Corsair Premium Sleeved PSU Cable Kit Type 5 White", 99, "type", "psu cable kit", "color", "white");
        add("ACCESSORY", "be quiet!", "be quiet! Light Wings Addressable RGB Controller", 19, "type", "fan/RGB controller");
        add("ACCESSORY", "APC", "APC Back-UPS BX950MI-GR 950VA", 119, "type", "UPS");
        add("ACCESSORY", "APC", "APC Back-UPS Pro BR1600SI 1600VA", 289, "type", "UPS");
        add("ACCESSORY", "Ergotron", "Ergotron LX Monitor Arm Matte Black", 179, "type", "monitor arm", "color", "black");
        add("ACCESSORY", "Ergotron", "Ergotron LX Monitor Arm White", 179, "type", "monitor arm", "color", "white");
        add("ACCESSORY", "Elgato", "Elgato Stream Deck MK.2", 149, "type", "stream controller");
        add("ACCESSORY", "Elgato", "Elgato Stream Deck Mini", 79, "type", "stream controller");
    }

    private void software() {
        add("SOFTWARE", "Microsoft", "Microsoft Windows 11 Home 64-bit OEM (DVD)", 119, "type", "operating system", "edition", "Home");
        add("SOFTWARE", "Microsoft", "Microsoft Windows 11 Pro 64-bit OEM (DVD)", 149, "type", "operating system", "edition", "Pro");
        add("SOFTWARE", "Microsoft", "Microsoft 365 Personal (1 year)", 99, "type", "office suite");
        add("SOFTWARE", "Microsoft", "Microsoft 365 Family (1 year)", 129, "type", "office suite");
        add("SOFTWARE", "Microsoft", "Microsoft Office Home 2024", 149, "type", "office suite");
        add("SOFTWARE", "Bitdefender", "Bitdefender Total Security (5 devices, 1 year)", 49, "type", "antivirus");
        add("SOFTWARE", "ESET", "ESET HOME Security Essential (3 devices, 1 year)", 59, "type", "antivirus");
        add("SOFTWARE", "Norton", "Norton 360 Deluxe (5 devices, 1 year)", 49, "type", "antivirus");
    }

    // ---------------------------------------------------------------- text helpers

    private static String fmtLen(double len) {
        return (len == Math.floor(len) ? String.valueOf((int) len) : String.valueOf(len)) + " m";
    }

    static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String simpleColor(String colorName) {
        String c = colorName.toLowerCase();
        if (c.contains("white") || c.equals("snow") || c.contains("pale grey")) return "white";
        if (c.equals("off-white")) return "white";
        if (c.contains("black") || c.equals("classic") || c.equals("onyx") || c.equals("carbon") || c.equals("graphite")) return "black";
        if (c.contains("grey")) return "grey";
        if (c.contains("red")) return "black/red";
        return c;
    }
}
