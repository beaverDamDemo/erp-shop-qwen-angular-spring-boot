-- Business data of the Mythic Chipworks shop. Everything here is readable by the
-- AI's read-only login, so table and column names are kept plain and the
-- COMMENTs double as documentation for AI-generated SQL.

CREATE TABLE category (
    id    BIGINT PRIMARY KEY,
    code  VARCHAR(20)  NOT NULL UNIQUE,
    name  VARCHAR(100) NOT NULL
);
COMMENT ON TABLE category IS 'Product categories, e.g. CPU, GPU, CASE, FAN, PREBUILT (the shop''s own pre-built PCs).';

CREATE TABLE supplier (
    id            BIGINT PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    contact_name  VARCHAR(100),
    email         VARCHAR(150),
    phone         VARCHAR(50),
    city          VARCHAR(100),
    country       VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);
COMMENT ON TABLE supplier IS 'Wholesale distributors the shop buys stock from.';

CREATE TABLE customer (
    id               BIGINT PRIMARY KEY,
    customer_number  VARCHAR(20)  NOT NULL UNIQUE,
    customer_type    VARCHAR(20)  NOT NULL CHECK (customer_type IN ('BUSINESS', 'INDIVIDUAL')),
    name             VARCHAR(150) NOT NULL,
    contact_name     VARCHAR(100),
    email            VARCHAR(150),
    phone            VARCHAR(50),
    city             VARCHAR(100),
    country          VARCHAR(100) NOT NULL,
    vat_number       VARCHAR(30),
    created_at       TIMESTAMPTZ  NOT NULL
);
COMMENT ON TABLE customer IS 'Customers: companies (BUSINESS, name = company name) and private persons (INDIVIDUAL).';

CREATE TABLE product (
    id                   BIGINT PRIMARY KEY,
    sku                  VARCHAR(30)   NOT NULL UNIQUE,
    name                 VARCHAR(200)  NOT NULL,
    brand                VARCHAR(100)  NOT NULL,
    category_id          BIGINT        NOT NULL REFERENCES category (id),
    default_supplier_id  BIGINT        REFERENCES supplier (id),
    description          TEXT,
    price                NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    stock_on_hand        INTEGER       NOT NULL DEFAULT 0,
    reorder_level        INTEGER       NOT NULL DEFAULT 0,
    is_prebuilt          BOOLEAN       NOT NULL DEFAULT false,
    active               BOOLEAN       NOT NULL DEFAULT true,
    attributes           JSONB         NOT NULL DEFAULT '{}'::jsonb,
    created_at           TIMESTAMPTZ   NOT NULL
);
COMMENT ON TABLE product IS 'Everything the shop sells, including its own pre-built PCs (is_prebuilt = true, parts in bom_item).';
COMMENT ON COLUMN product.price IS 'Retail price in EUR including VAT.';
COMMENT ON COLUMN product.stock_on_hand IS 'Units in stock now; always equals the sum of stock_movement.quantity.';
COMMENT ON COLUMN product.attributes IS 'Category-specific specs, numbers without units in the value and the unit in the key, e.g. {"color":"white","size_mm":120,"thickness_mm":25,"voltage_v":12} for a fan, {"fan_size_mm":140,"fan_count":3} for a case with included fans.';

CREATE INDEX product_category_idx ON product (category_id);
CREATE INDEX product_attributes_idx ON product USING GIN (attributes jsonb_path_ops);

CREATE TABLE bom_item (
    prebuilt_product_id   BIGINT  NOT NULL REFERENCES product (id),
    component_product_id  BIGINT  NOT NULL REFERENCES product (id),
    quantity              INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (prebuilt_product_id, component_product_id)
);
COMMENT ON TABLE bom_item IS 'Bill of materials: which component products (and how many) each pre-built PC is assembled from.';
CREATE INDEX bom_item_component_idx ON bom_item (component_product_id);

CREATE TABLE sales_invoice (
    id              BIGINT PRIMARY KEY,
    invoice_number  VARCHAR(30)   NOT NULL UNIQUE,
    customer_id     BIGINT        NOT NULL REFERENCES customer (id),
    invoice_date    DATE          NOT NULL,
    status          VARCHAR(20)   NOT NULL CHECK (status IN ('OPEN', 'PAID')),
    payment_method  VARCHAR(20)   NOT NULL CHECK (payment_method IN ('CARD', 'CASH', 'BANK_TRANSFER')),
    total_net       NUMERIC(12,2) NOT NULL,
    total_vat       NUMERIC(12,2) NOT NULL,
    total_gross     NUMERIC(12,2) NOT NULL,
    created_by      VARCHAR(50)   NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL
);
COMMENT ON TABLE sales_invoice IS 'Sales to customers. Amounts in EUR; VAT rate is 20 %.';
CREATE INDEX sales_invoice_customer_idx ON sales_invoice (customer_id);
CREATE INDEX sales_invoice_date_idx ON sales_invoice (invoice_date);

CREATE TABLE sales_invoice_line (
    id            BIGINT PRIMARY KEY,
    invoice_id    BIGINT        NOT NULL REFERENCES sales_invoice (id),
    line_no       INTEGER       NOT NULL,
    product_id    BIGINT        NOT NULL REFERENCES product (id),
    quantity      INTEGER       NOT NULL CHECK (quantity > 0),
    unit_price    NUMERIC(10,2) NOT NULL,
    discount_pct  NUMERIC(5,2)  NOT NULL DEFAULT 0,
    line_total    NUMERIC(12,2) NOT NULL,
    UNIQUE (invoice_id, line_no)
);
COMMENT ON COLUMN sales_invoice_line.unit_price IS 'Price per unit in EUR including VAT, before discount.';
COMMENT ON COLUMN sales_invoice_line.line_total IS 'quantity * unit_price minus discount, EUR including VAT.';
CREATE INDEX sales_invoice_line_product_idx ON sales_invoice_line (product_id);

CREATE TABLE supplier_delivery (
    id                  BIGINT PRIMARY KEY,
    delivery_number     VARCHAR(30)  NOT NULL UNIQUE,
    supplier_id         BIGINT       NOT NULL REFERENCES supplier (id),
    delivery_date       DATE         NOT NULL,
    supplier_reference  VARCHAR(50),
    received_by         VARCHAR(50)  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL
);
COMMENT ON TABLE supplier_delivery IS 'Goods received from a supplier (purchases).';
CREATE INDEX supplier_delivery_supplier_idx ON supplier_delivery (supplier_id);
CREATE INDEX supplier_delivery_date_idx ON supplier_delivery (delivery_date);

CREATE TABLE supplier_delivery_line (
    id           BIGINT PRIMARY KEY,
    delivery_id  BIGINT        NOT NULL REFERENCES supplier_delivery (id),
    line_no      INTEGER       NOT NULL,
    product_id   BIGINT        NOT NULL REFERENCES product (id),
    quantity     INTEGER       NOT NULL CHECK (quantity > 0),
    unit_cost    NUMERIC(10,2) NOT NULL,
    UNIQUE (delivery_id, line_no)
);
COMMENT ON COLUMN supplier_delivery_line.unit_cost IS 'Purchase price per unit in EUR excluding VAT.';
CREATE INDEX supplier_delivery_line_product_idx ON supplier_delivery_line (product_id);

CREATE TABLE stock_movement (
    id              BIGINT PRIMARY KEY,
    product_id      BIGINT       NOT NULL REFERENCES product (id),
    movement_type   VARCHAR(20)  NOT NULL CHECK (movement_type IN ('DELIVERY', 'SALE', 'ASSEMBLY_IN', 'ASSEMBLY_OUT')),
    quantity        INTEGER      NOT NULL CHECK (quantity <> 0),
    stock_after     INTEGER      NOT NULL,
    reference_type  VARCHAR(30),
    reference_id    BIGINT,
    note            VARCHAR(200),
    moved_at        TIMESTAMPTZ  NOT NULL
);
COMMENT ON TABLE stock_movement IS 'Every change of stock. quantity is positive for goods in (DELIVERY, ASSEMBLY_IN = a pre-built PC assembled) and negative for goods out (SALE, ASSEMBLY_OUT = parts used to assemble a pre-built PC). reference_type/reference_id point to SALES_INVOICE, SUPPLIER_DELIVERY or ASSEMBLY.';
CREATE INDEX stock_movement_product_idx ON stock_movement (product_id, moved_at);
