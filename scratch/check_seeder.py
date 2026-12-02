import re

# Let's inspect DemoDataSeederServiceImpl.java
with open('backend/src/main/java/com/no_student_left_behind/backend/service/impl/DemoDataSeederServiceImpl.java', 'r', encoding='utf-8') as f:
    text = f.read()

print("File length:", len(text))

