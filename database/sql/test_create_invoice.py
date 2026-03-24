#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Execute DDL SQL statements on remote database"""

import pymysql
import sys

# Database connection
DB_CONFIG = {
    'host': '124.222.222.13',
    'port': 6603,
    'user': 'SYSTEM',
    'password': 'alayadata123',
    'database': 'mall_manage_system',
    'charset': 'utf8mb4'
}

# Create bill_invoice_request table
CREATE_REQUEST_SQL = """
CREATE TABLE bill_invoice_request (
  id              BIGINT NOT NULL COMMENT '雪花ID',
  request_no      VARCHAR(32) NOT NULL UNIQUE COMMENT '申请编号',
  merchant_id     BIGINT NOT NULL COMMENT '商户ID',
  merchant_name   VARCHAR(100) COMMENT '商户名称（冗余）',
  title_type      TINYINT COMMENT '1=企业 2=个人',
  buyer_name      VARCHAR(100) NOT NULL COMMENT '开票抬头',
  buyer_tax_no    VARCHAR(30) COMMENT '税号',
  buyer_phone     VARCHAR(20) COMMENT '电话',
  buyer_email     VARCHAR(100) COMMENT '邮箱',
  deliver_type    VARCHAR(10) COMMENT '1=微信卡包 2=邮箱 1,2=两者',
  buyer_open_id   VARCHAR(100) COMMENT '微信OpenId',
  total_amount    DECIMAL(12,2) NOT NULL COMMENT '申请开票总金额',
  status          VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/DONE/FAILED',
  remark          VARCHAR(500) COMMENT '备注',
  create_by       VARCHAR(50) COMMENT '创建者',
  create_time     DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by       VARCHAR(50) COMMENT '更新者',
  update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted         TINYINT DEFAULT 0 COMMENT '删除标志',
  PRIMARY KEY (id),
  INDEX idx_merchant (merchant_id),
  INDEX idx_status (status),
  INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请表'
"""

# Create bill_invoice_request_item table
CREATE_ITEM_SQL = """
CREATE TABLE bill_invoice_request_item (
  id          BIGINT NOT NULL COMMENT '雪花ID',
  request_id  BIGINT NOT NULL COMMENT '申请ID',
  bill_id     BIGINT NOT NULL COMMENT '账单ID',
  bill_no     VARCHAR(32) COMMENT '账单编号（冗余）',
  amount      DECIMAL(12,2) COMMENT '该账单开票金额',
  PRIMARY KEY (id),
  UNIQUE KEY uk_bill (bill_id),
  INDEX idx_request (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='开票申请明细表'
"""

# Create bill_invoice_record table
CREATE_RECORD_SQL = """
CREATE TABLE bill_invoice_record (
  id                  BIGINT NOT NULL COMMENT '雪花ID',
  record_no           VARCHAR(32) NOT NULL UNIQUE COMMENT '发票记录编号',
  request_id          BIGINT NOT NULL COMMENT '关联申请ID',
  platform            VARCHAR(20) DEFAULT 'BAIWANG' COMMENT '开票平台: BAIWANG/...',
  platform_bill_no    VARCHAR(64) COMMENT '传给平台的业务单号（billNo）',
  platform_request_id VARCHAR(64) COMMENT '平台返回的requestId（排查用）',
  invoice_type        VARCHAR(10) COMMENT '1=数电普票 2=数电专票',
  invoice_no          VARCHAR(50) COMMENT '发票号码',
  invoice_date        DATETIME COMMENT '开票日期',
  invoice_amount      DECIMAL(12,2) COMMENT '发票金额',
  pdf_url             VARCHAR(500) COMMENT '发票PDF地址',
  qr_code             VARCHAR(500) COMMENT '查验二维码',
  status              VARCHAR(20) DEFAULT 'ACTIVE' COMMENT 'ACTIVE/RED_FLUSHED',
  red_flush_reason    VARCHAR(200) COMMENT '红冲原因',
  red_flush_time      DATETIME COMMENT '红冲时间',
  red_flush_by        VARCHAR(50) COMMENT '红冲操作人',
  original_record_id  BIGINT COMMENT '被红冲的原发票记录ID',
  create_by           VARCHAR(50) COMMENT '创建者',
  create_time         DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_by           VARCHAR(50) COMMENT '更新者',
  update_time         DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  deleted             TINYINT DEFAULT 0 COMMENT '删除标志',
  PRIMARY KEY (id),
  INDEX idx_request (request_id),
  INDEX idx_invoice_no (invoice_no),
  INDEX idx_platform (platform)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='发票记录表'
"""

def main():
    try:
        conn = pymysql.connect(**DB_CONFIG)
        cursor = conn.cursor()

        # Drop existing tables first
        print("Dropping existing tables...")
        for table in ['bill_invoice_request_item', 'bill_invoice_request', 'bill_invoice_record']:
            try:
                cursor.execute(f"DROP TABLE IF EXISTS {table}")
                conn.commit()
                print(f"  Dropped {table} (if existed)")
            except Exception as e:
                print(f"  Error dropping {table}: {e}")

        # Create bill_invoice_request
        print("\nCreating bill_invoice_request...")
        try:
            cursor.execute(CREATE_REQUEST_SQL)
            conn.commit()
            print("  Success!")
        except Exception as e:
            print(f"  Error: {e}")
            conn.rollback()

        # Create bill_invoice_request_item
        print("\nCreating bill_invoice_request_item...")
        try:
            cursor.execute(CREATE_ITEM_SQL)
            conn.commit()
            print("  Success!")
        except Exception as e:
            print(f"  Error: {e}")
            conn.rollback()

        # Create bill_invoice_record
        print("\nCreating bill_invoice_record...")
        try:
            cursor.execute(CREATE_RECORD_SQL)
            conn.commit()
            print("  Success!")
        except Exception as e:
            print(f"  Error: {e}")
            conn.rollback()

        # Insert workflow definition
        print("\nInserting workflow definition...")
        try:
            cursor.execute("""
                INSERT IGNORE INTO wf_process_definition (process_key, process_name, description, process_version, deleted)
                VALUES ('BILL', '账单审批流程', '账单需要经过营运经理和财务经理两级审批', 1, 0)
            """)
            conn.commit()
            print("  Success!")
        except Exception as e:
            print(f"  Error: {e}")
            conn.rollback()

        cursor.close()
        conn.close()

        # Verify
        print("\nVerifying tables...")
        conn2 = pymysql.connect(**DB_CONFIG)
        cursor2 = conn2.cursor()
        cursor2.execute("SHOW TABLES LIKE 'bill_invoice%'")
        tables = cursor2.fetchall()
        print(f"Tables created: {[t[0] for t in tables]}")
        cursor2.close()
        conn2.close()

    except Exception as e:
        print(f"Fatal error: {e}")
        sys.exit(1)

if __name__ == '__main__':
    main()
