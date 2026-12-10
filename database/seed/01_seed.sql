-- ResolveIQ Optional Reference Seed Data (Teams, Knowledge Base, System Settings)
-- Note: Create Admin / Support Engineer users via API or database setup with BCrypt-hashed passwords.

INSERT INTO teams (name, description, created_at)
VALUES
    ('Platform Infrastructure', 'Database, PostgreSQL, Spring Boot, Cloud Infrastructure, and DevOps incidents', CURRENT_TIMESTAMP),
    ('Network & VPN', 'Corporate VPN, DNS, firewall, Wi-Fi, and zero-trust connectivity issues', CURRENT_TIMESTAMP),
    ('Identity & Security', 'SSO, MFA, Active Directory, password resets, and security alerts', CURRENT_TIMESTAMP),
    ('Workplace Hardware & Endpoints', 'Laptops, monitors, OS patching, printers, and peripheral support', CURRENT_TIMESTAMP)
ON CONFLICT (name) DO NOTHING;

INSERT INTO knowledge_documents (title, content, category, source, created_at)
VALUES
    (
        'Troubleshooting Corporate VPN Connection Timeouts',
        '1. Verify your internet connectivity and confirm no captive portal is blocking UDP 443 or TCP 443. 2. Disconnect and reconnect the VPN client, then flush local DNS cache (ipconfig /flushdns on Windows or dscacheutil -flushcache on macOS). 3. Confirm your MFA push notification was approved within 60 seconds. 4. If Error 789 or TLS handshake failure persists, switch to the secondary VPN gateway in client settings and escalate to Network & VPN.',
        'Network',
        'IT Operations Runbook',
        CURRENT_TIMESTAMP
    ),
    (
        'Resolving Spring Boot PostgreSQL Connection Refused Errors',
        '1. Confirm PostgreSQL service is running on port 5432 and reachable from the application host. 2. Verify DB_URL, DB_USERNAME, and DB_PASSWORD environment variables match the target database. 3. For Neon or managed cloud PostgreSQL, append ?sslmode=require to the JDBC URL. 4. Check HikariCP pool exhaustion logs and verify max-pool-size does not exceed database connection limits.',
        'Database',
        'Platform Engineering KB',
        CURRENT_TIMESTAMP
    ),
    (
        'Resetting Locked SSO / MFA Accounts',
        '1. Accounts automatically lock for 15 minutes after 5 failed login attempts. 2. Employees can reset their SSO password via the self-service portal using backup email or authenticator code. 3. If a user lost their MFA device, an Identity & Security engineer must verify employee identity and issue a temporary MFA bypass token.',
        'Security',
        'IAM Security Policy',
        CURRENT_TIMESTAMP
    )
ON CONFLICT DO NOTHING;

INSERT INTO system_settings (setting_key, setting_value, description, updated_at)
VALUES
    ('ai.auto_analyze_on_create', 'true', 'Automatically trigger asynchronous AI analysis when a ticket is created', CURRENT_TIMESTAMP),
    ('tickets.default_priority', 'MEDIUM', 'Default priority assigned when a ticket is created without an explicit priority', CURRENT_TIMESTAMP),
    ('teams.default_max_workload', '10', 'Default maximum active ticket capacity for newly added support engineers', CURRENT_TIMESTAMP),
    ('rag.similarity_threshold', '0.25', 'Minimum cosine similarity score required for RAG knowledge retrieval', CURRENT_TIMESTAMP)
ON CONFLICT (setting_key) DO NOTHING;
