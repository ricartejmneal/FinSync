CREATE USER IF NOT EXISTS 'finsync_app'@'localhost'
IDENTIFIED BY 'fBTXwSVfxccF5V9HrAEa5PL7EFZ2UAgN';

ALTER USER 'finsync_app'@'localhost'
IDENTIFIED BY 'fBTXwSVfxccF5V9HrAEa5PL7EFZ2UAgN';

GRANT SELECT, INSERT, UPDATE ON finsync.finsync_users
TO 'finsync_app'@'localhost';