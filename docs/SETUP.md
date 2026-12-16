Tic-Tac-Toe Spring Boot Project Documentation
=============================================

This project is a simple implementation of the Tic-Tac-Toe game using Spring Boot. The game is played between two players, one using 'X' and the other using 'O'. The game is played on a 3x3 grid. The player who succeeds in placing three of their marks in a horizontal, vertical, or diagonal row wins the game.

The project is implemented using Spring Boot, The project is built using Maven.

The project is divided into the following packages:

1. **controller**: Contains the controller classes for the game.
2. **model**: Contains the model classes for the game.
3. **service**: Contains the service classes for the game.
4. **repository**: Contains the repository classes for the game.
5. **config**: Contains the configuration classes for the game.
6. **dto**: Data Transfer Objects for API communication

This document provides an overview of how to set up, build, and run the Tic-Tac-Toe Spring Boot application.

### Prerequisites
### 1. **Install Java Development Kit (JDK)**:
The project requires Java 21, or you can download and install it from the [Oracle website](https://www.oracle.com/de/java/technologies/downloads/#java21).
or you can use the following command to install it on Ubuntu:

```bash
sudo apt update
sudo apt install openjdk-21-jdk
```
**Install using Homebrew** :
```bash
brew install openjdk@21
```
Set Java 21 as the default version
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21
export PATH=$JAVA_HOME/bin:$PATH
```

verify the installation using the following command:
```bash
java -version
```


### 2. **Install Apache Maven**:
Maven is required to manage dependencies and build the project.

Install Maven using Homebrew:
```bash
brew install maven
```
Verify Maven installation
```bash
mvn -version
```

### 3. **Database**:
The application uses MySQL as its database.

Install postgres using Homebrew:
```bash
brew install postgres
```

create a database for the application:
```bash
CREATE DATABASE tictactoe;
```

### 4. **IDE**:
You can use any IDE of your choice to run the project. I recommend using IntelliJ IDEA.

Dependencies
------------
The application includes the following main dependencies:
1.	**Spring Boot Starter:** Provides core Spring Boot components for building the application.
2.	**MySQL Connector:** Connects the application to the MySQL database.
3.	**Lombok:** Reduces boilerplate code by automatically generating getters, setters, and constructors.
4.	**Spring Boot Starter Test:** Provides testing support for the application.

These dependencies are managed via Maven, and their versions are aligned with the Spring Boot release being used.

### Build and Run the Application
To build and run the application, follow these steps:

1. Clone the repository using the following command:
```bash
git clone
```
2. Navigate to the project directory:
```bash
cd tic-tac-toe-spring-boot
```
3. Build the project using Maven:
```bash
mvn clean install
```
4. Run the application using the following command:
```bash
mvn spring-boot:run
```
The application will start on port 8080........

5. Run the database postgres using the following command:
```bash
brew services start postgresql@14
brew services stop postgresql@14
brew services restart postgresql@14

```
6. Run the REDIS server
```bash
redis-server
```
- check the redis server using the following command:
```bash
redis-cli ping   # Should return PONG
```

7. Run the application using the following command:
```bash
  mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8080 --playerType=player1"
  mvn spring-boot:run -Dspring-boot.run.arguments="--server.port=8081 --playerType=player2" 
```

