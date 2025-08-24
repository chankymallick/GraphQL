-- SQL Server DDL and seed data for GraphQL demo users
DROP TABLE IF EXISTS dbo.GraphQLUsers;

CREATE TABLE dbo.GraphQLUsers (
    id      NVARCHAR(50)  NOT NULL PRIMARY KEY,
    name    NVARCHAR(100) NOT NULL,
    email   NVARCHAR(150) NOT NULL,
    age     INT           NULL,
    role    NVARCHAR(50)  NULL,
    active  BIT           NOT NULL,
    city    NVARCHAR(100) NULL
);

INSERT INTO dbo.GraphQLUsers (id, name, email, age, role, active, city) VALUES
('1','Alice','alice@example.com',28,'ADMIN',1,'New York'),
('2','Bob','bob@example.com',32,'USER',0,'London'),
('3','Charlie','charlie@example.com',24,'USER',1,'Paris');
