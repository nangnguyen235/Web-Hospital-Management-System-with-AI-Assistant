# CI/CD của HIS

Tài liệu mô tả hai workflow trong `.github/workflows/`: `ci.yml` (kiểm thử) và `deploy.yml` (triển khai).

## 1. Tổng quan

| Workflow | Khi nào chạy | Làm gì | Deploy? |
| --- | --- | --- | --- |
| `ci.yml` | Pull Request vào `main` hoặc `baseline`; mỗi lần `main` đổi; chạy tay (`workflow_dispatch`) | Kiểm thử backend và frontend | Không |
| `deploy.yml` | Mỗi lần `baseline` đổi; chạy tay | Test lại, build image, đẩy GHCR, SSH vào EC2, đẩy frontend lên Cloudflare Pages | Có |

Nhánh `main` chỉ chạy CI, không ảnh hưởng máy chủ.

## 2. `ci.yml`

Hai job chạy song song trên `ubuntu-latest`, quyền chỉ `contents: read`.

**Backend** (thư mục `backend/`):
1. Cài Temurin JDK 21, bật cache Maven.
2. `chmod +x mvnw && ./mvnw -B verify`: chạy unit test, Spring Modulith, ArchUnit và test tích hợp bằng Testcontainers (MySQL thật).
3. Bước cuối luôn chạy (`if: always()`): lưu sơ đồ module `backend/his-app/target/spring-modulith-docs` thành artifact `so-do-module`.

**Frontend** (thư mục `frontend/`):
1. Cài Node theo `frontend/.nvmrc`, cache npm theo `package-lock.json`.
2. `npm ci`, `npm run lint`, `npm run test`, `npm run build`.

Chạy lại đúng các lệnh này ở máy mình trước khi đẩy mã (xem Phần A bước 7 trong `docs/trien-khai.md`).

## 3. `deploy.yml`

Chỉ chạy từ nhánh `baseline`. Hàng đợi `concurrency: deploy` không hủy lần chạy đang dở, nên hai lần deploy không chạy chồng nhau.

Các job:

| Job | Phụ thuộc | Việc chính |
| --- | --- | --- |
| `test` | — | `./mvnw -B verify` lần nữa trước khi deploy |
| `frontend` | — | lint, test, build với `VITE_API_URL=https://api.nangnguyen.me`, rồi `wrangler pages deploy` lên project `thehos` |
| `image` | `test` | Build `backend/` bằng Buildx, đẩy lên `ghcr.io/nangnguyen235/his-backend` với hai tag `latest` và mã commit |
| `deploy` | `image` | Copy `compose.yaml`, `nginx/conf.d`, `scripts/backup-mysql.sh` lên `/opt/his`, rồi SSH chạy `docker compose pull` và `up -d --remove-orphans` |

Sau khi `up`, script SSH khởi động lại `nginx` để nạp cấu hình mới, rồi chờ container `backend` có trạng thái `healthy` tối đa 36 lần x 5 giây (3 phút). Quá hạn thì in `docker compose ps`, 150 dòng log backend và thoát mã 1, nên workflow đỏ.

## 4. Secret cần cấu hình

Vào Settings > Secrets and variables > Actions của repo:

| Secret | Dùng cho |
| --- | --- |
| `EC2_HOST` | IP hoặc tên máy chủ EC2 (đổi IP thì phải sửa) |
| `EC2_USER` | Tài khoản SSH, thường là `ubuntu` |
| `EC2_SSH_KEY` | Khóa riêng SSH dùng cho deploy |
| `CLOUDFLARE_API_TOKEN` | Đẩy frontend lên Pages |
| `CLOUDFLARE_ACCOUNT_ID` | Tài khoản Cloudflare |

Đăng nhập GHCR dùng `GITHUB_TOKEN` có sẵn, không cần tạo secret. Không ghi giá trị secret vào repo hay vào tài liệu.

## 5. Khi CI đỏ

| Triệu chứng trong log | Nguyên nhân thường gặp | Cách xử lý |
| --- | --- | --- |
| `there is no POM in this directory (.../backend)` | Chưa có `backend/pom.xml` trên nhánh đang kiểm thử | Merge hoặc rebase để có file đó (file thuộc nhiệm vụ nhóm trưởng) |
| `Failed to resolve import ... Does the file exist?` ở vite/vitest | Một file frontend được import nhưng chưa có trên nhánh | Đợi hoặc rebase sau khi task chứa file đó được merge |
| Backend job đỏ ở Testcontainers | Runner không dựng được container MySQL | Chạy lại job; kiểm tra phiên bản image MySQL trong test |
| Deploy đỏ ở bước SSH | IP EC2 đã đổi hoặc khóa SSH sai | Sửa secret `EC2_HOST`, `EC2_SSH_KEY` và bản ghi DNS `api` |
| Deploy báo `backend chưa healthy` | Thiếu hoặc sai biến trong `/opt/his/.env`, hoặc Flyway lỗi | Đọc 150 dòng log in ra ở cuối job |

Khi mới ghép một phần task vào `main`, build thiếu module nên CI đỏ là bình thường; sau khi đủ task thì Re-run jobs.
