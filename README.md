# CS410 Group Project
### Members:
- Jordan Clifton
- Aaron Eagleton

### Member Contributions:
#### Jordan Clifton
**Milestone 1:** Created the original ER diagram and CREATE TABLE statements (w/keys 
and constraints) that we used to build out our program. The sentences on how we intend 
to enforce D7.

**Milestone 2:** Implemented `new-class`, `add-category`, `add-assignment`, and 
`add-student`. Used AI to convert the project to a maven project. Created and turned 
in the Milestone 2 Status Note.

**Milestone 3:** Used AI to restructure the project such that not all classes are in 
one main file. Implemented `show-categories`, `show-assignments`, `show-students`, 
and `grade` commands.

#### Aaron Eagleton
**Milestone 1:** Verified ER diagram and CREATE TABLE statements.

**Milestone 2:** Implemented `list-classes`, `select-class`, and `show-class`

**Milestone 3:** 

## Setup Steps
MySQL version: 8.0.46

### How to load schema.sql and dump.sql
**NEED TO COMPLETE THIS SECTION**

### How to configure credentials
**NEED TO COMPLETE THIS SECTION**

### Compiling and Running
#### This is a Maven project and will require maven to compile

To compile the code package run
```
mvn package
```

Then to run the compiled package run
```
java -jar target/gradebook-1.0-SNAPSHOT.jar
```

## AI Disclaimer:
Generative AI was used in this project.

### Milestone 1 Usage
Generative AI (Google Gemini) was used as a scaffolding tool during milestone 1. 
Specifically, it was consulted to format the initial SQL CREATE TABLE statements 
based on specifications and to generate a boilerplate Java JDBC connection test 
script for verifying database connection. All schema design decisions, 
primary/foreign key relationships, and application logic were reviewed, verified, 
and refined by us.

### Milestone 2 Usage
- Generative AI (Google Gemini - Jordan) was used to create the EnvLoader class. I felt this
  acceptable as the class has nothing to do with the content of the project
  (databases) and is only used to load private .env variables in order to protect 
  our public github repo from potential abuse.

- Generative AI (Claude - Aaron) was used to help diagnose and fix a problem found in
  milestone 1 schema. It found 3 things, which were loose CHECK constraints,
  a single name column on student instead of lastname / first and an error in
  computing total grade. I also used it to help framework/scaffold for listClasses,
  the error handling loops in main per command, and it wrote the formatting for printTable
  as I did not want to manually format it. 

- Generative AI (Kiro - Jordan) was used to convert our standalone java project to use Maven.
  I was specific with my prompt in that I did not want to it to change any of our java code 
  and that I only wanted it to convert the project to Maven. I worked around with it until I 
  was happy with how the Maven setup was done.

### Final Milstone Usage
- Generative AI (Kiro - Jordan) was used to restructure the program so that not all of the 
  code was in one big main file. I was specific in my prompt that it should not change any 
  of the code and was only to move code around.