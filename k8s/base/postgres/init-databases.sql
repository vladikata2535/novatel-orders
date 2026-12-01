create role orders login password 'orders';
create database orders owner orders;

create role billing login password 'billing';
create database billing owner billing;

create role provisioning login password 'provisioning';
create database provisioning owner provisioning;

create role notifications login password 'notifications';
create database notifications owner notifications;
