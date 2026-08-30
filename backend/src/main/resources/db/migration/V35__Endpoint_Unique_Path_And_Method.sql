-- An endpoint is identified by path + HTTP method, not by path alone.
-- This allows GET /api/v1/x and POST /api/v1/x to be registered as separate endpoints.
ALTER TABLE endpoints DROP CONSTRAINT IF EXISTS endpoints_url_pattern_key;
ALTER TABLE endpoints ADD CONSTRAINT uq_endpoints_url_pattern_http_method
    UNIQUE (url_pattern, http_method);
