path = 'backend/src/main/java/com/no_student_left_behind/backend/service/impl/DemoDataSeederServiceImpl.java'
with open(path, 'r', encoding='utf-8') as f:
    content = f.read()

content = content.replace("import com.no_student_left_behind.backend.entity.enums.RoleName;",
                          "import com.no_student_left_behind.backend.entity.RoleName;")

with open(path, 'w', encoding='utf-8') as f:
    f.write(content)

print("Updated import in DemoDataSeederServiceImpl.java")

