-- Duoc goi tu cai-dat-csdl.bat; $(MK) la mat khau ngau nhien do file .bat sinh ra.
-- Tai khoan "mailapp" chi co quyen trong MailDB, khong dung toi cac CSDL khac tren may.
IF SERVERPROPERTY('IsIntegratedSecurityOnly') = 1
    PRINT 'CHU Y: SQL Server dang chi cho dang nhap bang Windows. Vao SSMS > Properties > Security,'
        + ' chon "SQL Server and Windows Authentication mode" roi khoi dong lai dich vu SQL Server.';

IF DB_ID('MailDB') IS NULL CREATE DATABASE MailDB;
GO
IF SUSER_ID('mailapp') IS NULL CREATE LOGIN mailapp WITH PASSWORD = '$(MK)';
ELSE ALTER LOGIN mailapp WITH PASSWORD = '$(MK)';
GO
USE MailDB;
IF USER_ID('mailapp') IS NULL CREATE USER mailapp FOR LOGIN mailapp;
ALTER ROLE db_owner ADD MEMBER mailapp;
GO
