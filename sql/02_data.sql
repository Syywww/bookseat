USE seat_reserve;

INSERT IGNORE INTO sys_role (code, name) VALUES
  ('USER', '普通用户'),
  ('VENUE_ADMIN', '场馆管理员'),
  ('PLATFORM_ADMIN', '平台管理员');
