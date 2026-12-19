package com.portfolio.erpqwen.computerpartsshop.seed;

import java.util.List;
import java.util.Map;

/** The shop's own pre-built PCs. Components are referenced by their exact catalog name. */
final class Prebuilts {

    record Part(String productName, int quantity) {
    }

    record Prebuilt(String name, String usage, String color, String formFactor, List<Part> parts) {
    }

    private static final String WIN_HOME = "Microsoft Windows 11 Home 64-bit OEM (DVD)";
    private static final String WIN_PRO = "Microsoft Windows 11 Pro 64-bit OEM (DVD)";

    private static Part p(String name) {
        return new Part(name, 1);
    }

    private static Part p(String name, int qty) {
        return new Part(name, qty);
    }

    static final List<Prebuilt> ALL = List.of(
            new Prebuilt("Mythic Chipworks Ember Office", "office", "black", "Micro-ATX", List.of(
                    p("AMD Ryzen 5 8600G Processor (Box)"),
                    p("ASRock B650M Pro RS"),
                    p("Crucial Pro 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Crucial P3 Plus 1TB M.2 NVMe SSD"),
                    p("Corsair CX650 Power Supply"),
                    p("Lian Li A3-mATX Black Micro-ATX tower Case"),
                    p("DeepCool AK400 CPU Air Cooler"),
                    p("ARCTIC P12 PWM PST Case Fan (120 mm x 25 mm, 12V)", 2),
                    p(WIN_PRO))),
            new Prebuilt("Mythic Chipworks Ember Gaming RTX 4060", "gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 5 5600 Processor (Box)"),
                    p("MSI MAG B550 TOMAHAWK"),
                    p("Corsair Vengeance LPX 16GB (2x8GB) DDR4-3200"),
                    p("Crucial P3 Plus 1TB M.2 NVMe SSD"),
                    p("MSI GeForce RTX 4060 8GB VENTUS 2X OC"),
                    p("Corsair CX650 Power Supply"),
                    p("Montech AIR 903 MAX Black ATX mid tower Case"),
                    p("ARCTIC Freezer 36 CPU Air Cooler"),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Ember Gaming RTX 5060", "gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 5 7600 Processor (Box)"),
                    p("MSI PRO B650M-A WIFI"),
                    p("Kingston FURY Beast 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Kingston NV3 1TB M.2 NVMe SSD"),
                    p("MSI GeForce RTX 5060 8GB VENTUS 2X OC"),
                    p("Corsair CX650 Power Supply"),
                    p("Corsair 4000D Airflow Black ATX mid tower Case"),
                    p("Thermalright Peerless Assassin 120 SE CPU Air Cooler"),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Ember Gaming RTX 5060 Ti Frost", "gaming", "white", "ATX", List.of(
                    p("AMD Ryzen 5 7600 Processor (Box)"),
                    p("ASRock B650M Pro RS"),
                    p("Kingston FURY Beast White 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Kingston NV3 1TB M.2 NVMe SSD"),
                    p("Gigabyte GeForce RTX 5060 Ti 16GB AERO OC"),
                    p("Corsair RM750e Power Supply"),
                    p("Corsair 4000D Airflow White ATX mid tower Case"),
                    p("Thermalright Peerless Assassin 120 SE White ARGB CPU Air Cooler"),
                    p("ARCTIC P12 PWM PST White Case Fan (120 mm x 25 mm, 12V)", 1),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Wyrm RTX 5060 Ti", "gaming", "black", "ATX", List.of(
                    p("Intel Core i5-14600KF Processor (Box)"),
                    p("MSI MAG B760 TOMAHAWK WIFI"),
                    p("Kingston FURY Beast 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Kingston NV3 2TB M.2 NVMe SSD"),
                    p("ZOTAC GAMING GeForce RTX 5060 Ti 16GB Twin Edge"),
                    p("MSI MAG A750GL PCIE5 Power Supply"),
                    p("NZXT H5 Flow (2024) Black ATX mid tower Case"),
                    p("DeepCool AK620 CPU Air Cooler"),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Wyrm RTX 5070", "gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 7 9700X Processor (Box)"),
                    p("MSI MAG B650 TOMAHAWK WIFI"),
                    p("G.Skill Flare X5 32GB (2x16GB) DDR5-6000 CL30"),
                    p("WD_BLACK SN7100 2TB M.2 NVMe SSD"),
                    p("ASUS PRIME GeForce RTX 5070 12GB OC"),
                    p("be quiet! Pure Power 12 M 750W Power Supply"),
                    p("Fractal Design North Charcoal Black ATX mid tower Case"),
                    p("be quiet! Dark Rock 5 CPU Air Cooler"),
                    p("Noctua NF-A12x25 PWM Case Fan (120 mm x 25 mm, 12V)", 2),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Wyrm RTX 5070 Frost", "gaming", "white", "ATX", List.of(
                    p("AMD Ryzen 7 9700X Processor (Box)"),
                    p("ASUS ROG STRIX B650-A GAMING WIFI"),
                    p("Corsair Vengeance RGB White 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Samsung 990 EVO Plus 2TB M.2 NVMe SSD"),
                    p("Gigabyte GeForce RTX 5070 12GB AERO OC"),
                    p("Corsair RM850x White Power Supply"),
                    p("NZXT H6 Flow White ATX mid tower Case"),
                    p("ARCTIC Liquid Freezer III Pro 360 A-RGB White AIO Liquid Cooler"),
                    p("ARCTIC P12 PWM PST A-RGB White Case Fan (120 mm x 25 mm, 12V)", 3),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Wyrm RX 9070", "gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 7 9700X Processor (Box)"),
                    p("Gigabyte B850 AORUS ELITE WIFI7"),
                    p("Corsair Vengeance 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Kingston KC3000 2TB M.2 NVMe SSD"),
                    p("PowerColor Hellhound Radeon RX 9070 16GB"),
                    p("be quiet! Pure Power 12 M 850W Power Supply"),
                    p("be quiet! Pure Base 501 Airflow Black ATX mid tower Case"),
                    p("be quiet! Pure Loop 2 240 AIO Liquid Cooler"),
                    p("be quiet! Pure Wings 3 120mm PWM Case Fan (120 mm x 25 mm, 12V)", 2),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Wyrm RX 9070 XT", "gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 7 7800X3D Processor (Box)"),
                    p("Gigabyte B650 AORUS ELITE AX"),
                    p("Kingston FURY Beast RGB 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Lexar NM790 2TB M.2 NVMe SSD"),
                    p("Sapphire PULSE Radeon RX 9070 XT 16GB"),
                    p("Seasonic FOCUS GX-850 (ATX 3) Power Supply"),
                    p("Lian Li LANCOOL 216 Black ATX mid tower Case"),
                    p("Thermalright Phantom Spirit 120 SE CPU Air Cooler"),
                    p("ARCTIC P12 PWM PST Case Fan (120 mm x 25 mm, 12V)", 2),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Phoenix RTX 5070 Ti", "high-end gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 7 9800X3D Processor (Box)"),
                    p("MSI MAG X870 TOMAHAWK WIFI"),
                    p("G.Skill Trident Z5 Neo RGB 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Samsung 990 PRO 2TB M.2 NVMe SSD"),
                    p("ASUS TUF Gaming GeForce RTX 5070 Ti 16GB OC"),
                    p("Corsair RM850x Power Supply"),
                    p("Lian Li O11 Dynamic EVO Black ATX mid tower Case"),
                    p("ARCTIC Liquid Freezer III Pro 360 AIO Liquid Cooler"),
                    p("Lian Li UNI FAN SL-INF 120 Case Fan (120 mm x 25 mm, 12V)", 6),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Phoenix RTX 5070 Ti Frost", "high-end gaming", "white", "ATX", List.of(
                    p("AMD Ryzen 7 9800X3D Processor (Box)"),
                    p("ASRock X870 Steel Legend WiFi"),
                    p("G.Skill Trident Z5 Neo RGB White 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Samsung 990 PRO 2TB M.2 NVMe SSD"),
                    p("Gigabyte GeForce RTX 5070 Ti 16GB AERO OC"),
                    p("Lian Li EDGE EG1000 Power Supply"),
                    p("Lian Li O11 Dynamic EVO White ATX mid tower Case"),
                    p("Lian Li Galahad II Trinity 360 White AIO Liquid Cooler"),
                    p("Lian Li UNI FAN SL-INF 120 White Case Fan (120 mm x 25 mm, 12V)", 6),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Phoenix RTX 5080", "high-end gaming", "black", "ATX", List.of(
                    p("Intel Core Ultra 7 265K Processor (Box)"),
                    p("MSI MAG Z890 TOMAHAWK WIFI"),
                    p("Corsair Vengeance RGB 32GB (2x16GB) DDR5-6400 CL32"),
                    p("WD_BLACK SN850X 2TB M.2 NVMe SSD"),
                    p("MSI GeForce RTX 5080 16GB GAMING TRIO OC"),
                    p("Corsair RM1000x Power Supply"),
                    p("Corsair 5000D Airflow Black ATX mid tower Case"),
                    p("Corsair iCUE LINK TITAN 360 RX RGB AIO Liquid Cooler"),
                    p("Corsair iCUE LINK RX120 RGB Case Fan (120 mm x 25 mm, 12V)", 3),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Leviathan RTX 5090", "enthusiast gaming", "black", "ATX", List.of(
                    p("AMD Ryzen 9 9950X3D Processor (Box)"),
                    p("ASUS ROG STRIX X870E-E GAMING WIFI"),
                    p("G.Skill Trident Z5 RGB 64GB (2x32GB) DDR5-6000 CL30"),
                    p("Samsung 9100 PRO 4TB M.2 NVMe SSD"),
                    p("ASUS ROG Astral GeForce RTX 5090 32GB OC"),
                    p("Seasonic VERTEX GX-1200 Power Supply"),
                    p("Fractal Design Torrent Black ATX mid tower Case"),
                    p("Noctua NH-D15 G2 CPU Air Cooler"),
                    p("Noctua NF-A14x25 G2 PWM Case Fan (140 mm x 25 mm, 12V)", 2),
                    p(WIN_PRO))),
            new Prebuilt("Mythic Chipworks Leviathan RTX 5080 Frost", "enthusiast gaming", "white", "ATX", List.of(
                    p("Intel Core Ultra 9 285K Processor (Box)"),
                    p("ASUS ROG STRIX Z890-E GAMING WIFI"),
                    p("Corsair Vengeance RGB White 64GB (2x32GB) DDR5-6000 CL30"),
                    p("Samsung 9100 PRO 4TB M.2 NVMe SSD"),
                    p("Gigabyte GeForce RTX 5080 16GB AERO OC"),
                    p("Corsair RM1000x White Power Supply"),
                    p("HYTE Y70 Snow White ATX mid tower Case"),
                    p("NZXT Kraken Elite 360 RGB White AIO Liquid Cooler"),
                    p("Corsair RS120 White Case Fan (120 mm x 25 mm, 12V)", 3),
                    p(WIN_PRO))),
            new Prebuilt("Mythic Chipworks Pixie ITX RX 9060 XT", "compact gaming", "green", "Mini-ITX", List.of(
                    p("AMD Ryzen 5 9600X Processor (Box)"),
                    p("ASRock B650I Lightning WiFi"),
                    p("Kingston FURY Beast 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Crucial T500 1TB M.2 NVMe SSD"),
                    p("XFX Swift Radeon RX 9060 XT 16GB"),
                    p("Corsair SF750 Platinum Power Supply"),
                    p("Fractal Design Terra Jade Mini-ITX Case"),
                    p("Noctua NH-L9a-AM5 chromax.black CPU Air Cooler"),
                    p(WIN_HOME))),
            new Prebuilt("Mythic Chipworks Golem Workstation", "workstation", "black", "ATX", List.of(
                    p("AMD Ryzen 9 9950X Processor (Box)"),
                    p("Gigabyte X870E AORUS MASTER"),
                    p("Kingston FURY Beast 64GB (2x32GB) DDR5-6000 CL30"),
                    p("Samsung 990 PRO 4TB M.2 NVMe SSD"),
                    p("Seagate IronWolf 8TB 3.5\" Hard Drive"),
                    p("PNY GeForce RTX 5070 Ti 16GB OC Triple Fan"),
                    p("be quiet! Straight Power 12 1000W Power Supply"),
                    p("be quiet! Shadow Base 800 FX Black ATX mid tower Case"),
                    p("be quiet! Silent Loop 3 360 AIO Liquid Cooler"),
                    p(WIN_PRO))),
            new Prebuilt("Mythic Chipworks Golem Office Pro", "office", "white", "Micro-ATX", List.of(
                    p("Intel Core Ultra 5 225 Processor (Box)"),
                    p("Gigabyte B860M AORUS ELITE WIFI6E ICE"),
                    p("Crucial Pro 32GB (2x16GB) DDR5-6000 CL30"),
                    p("Samsung 990 EVO Plus 1TB M.2 NVMe SSD"),
                    p("be quiet! Pure Power 12 M 650W Power Supply"),
                    p("Fractal Design Pop Air White ATX mid tower Case"),
                    p("ARCTIC Freezer 36 A-RGB White CPU Air Cooler"),
                    p(WIN_PRO))));

    /** Attributes shown on a pre-built PC, derived from its parts. */
    static Map<String, Object> attributes(Prebuilt pc, String cpu, String gpu, int ramGb, String storage) {
        Map<String, Object> m = Catalog.map("usage", pc.usage(), "color", pc.color(), "form_factor", pc.formFactor(),
                "cpu", cpu, "ram_gb", ramGb, "storage", storage);
        m.put("gpu", gpu == null ? "integrated graphics" : gpu);
        return m;
    }

    private Prebuilts() {
    }
}
