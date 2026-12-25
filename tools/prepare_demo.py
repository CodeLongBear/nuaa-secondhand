"""在根目录执行，先构建后端和前端 demo 模式。"""
from pathlib import Path
import re
import shutil
from zipfile import ZipFile

root = Path(__file__).resolve().parents[1]
out = root / "delivery" / "demo"
out.mkdir(parents=True, exist_ok=True)
jar = root / "backend/target/secondhand-1.0.0.jar"
with ZipFile(jar) as package:
    if any(name.endswith("application-local.yml") for name in package.namelist()):
        raise RuntimeError("JAR 包含本地配置")
    assert any("/h2-" in name for name in package.namelist())
shutil.copyfile(jar, out / "campus.jar")
sql = (root / "sql/init.sql").read_text(encoding="utf8").split("USE campus_secondhand;")[1]
sql = re.sub(r"\) ENGINE=.*?;", ");", sql)
sql = re.sub(r" COMMENT '[^']*'", "", sql)
sql = re.sub(r"(?m)^ +KEY .*\n", "", sql)
sql = re.sub(r",\s*\);", "\n);", sql)
sql += "\nINSERT INTO tb_user(student_no,nickname,school,credit) VALUES ('20210002','买家同学','计算机学院',0);\n"
(out / "demo.sql").write_text(sql, encoding="utf8")
uploads = out / "uploads"
uploads.mkdir(exist_ok=True)
photos = set(re.findall(r"/uploads/(photo[0-9]{2}\.jpg)", sql))
if len(photos) != 20:
    raise RuntimeError("演示数据需要 20 张商品照片")
for name in photos:
    shutil.copyfile(root / "backend/uploads" / name, uploads / name)
dist = root / "frontend/dist"
if any("http://localhost:8081" in f.read_text(encoding="utf8") for f in (dist / "assets").glob("api-*.js")):
    raise RuntimeError("请先使用 npm run build -- --mode demo")
shutil.copytree(dist, out / "static", dirs_exist_ok=True)
shutil.copyfile(root / "tools/Demo.java", out / "Demo.java")
(out / "start-demo.bat").write_bytes(b'@echo off\r\ncd /d "%~dp0"\r\njava Demo.java\r\npause\r\n')
