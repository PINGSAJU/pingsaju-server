# 배포

`Dockerfile`로 만든 이미지를 올린다. 컨테이너를 돌리고 디스크를 붙일 수 있는 곳이면 어디든 된다.

## 배포할 곳의 조건

- **디스크가 유지되어야 한다.** 공유한 풀이는 SQLite 파일 하나(`/data/shares.db`)에 있다. `/data`에 볼륨을 붙이지 않으면 다시 배포할 때마다 공유 링크가 모두 사라진다.
- **서버는 한 대만 띄운다.** 만드는 중인 풀이와 요청 횟수는 메모리에 있고, SQLite 파일은 여러 서버가 나눠 쓸 수 없다.
- 계속 켜져 있어야 한다. 서버가 꺼지면 24시간 보관하는 풀이가 사라진다. 이미 만든 공유 링크는 남는다.
- 볼륨은 컨테이너 사용자(uid 10001)가 쓸 수 있어야 한다.

## 환경변수

비밀값은 배포 서비스의 비밀값 설정에만 넣는다.

| 이름 | 넣을 값 | 비밀값 |
| --- | --- | --- |
| CLIENT_ORIGIN | 배포된 프론트 주소. 끝에 `/`를 붙이지 않는다 | |
| FORWARD_HEADERS | 프록시 뒤면 `native` | |
| SHARE_DB_PATH | 이미지 기본값이 `/data/shares.db`라 그대로 둔다 | |
| READINGS_PER_HOUR | 기본값 20 | |
| DISCORD_WEBHOOK_URL | 디스코드 웹훅 주소 | 예 |
| ANTHROPIC_API_KEY | AI 풀이(#8)가 들어오면 쓴다 | 예 |

`FORWARD_HEADERS=native`는 사설 IP에서 온 프록시만 믿는다. 배포한 뒤 서로 다른 네트워크에서 요청했을 때 횟수가 따로 세어지는지 확인한다. 프록시가 공인 IP를 쓰면 모든 사용자가 한 IP로 세어진다.

## 실행

```bash
docker build -t pingsaju-server .
docker run -d --name pingsaju -p 4000:4000 \
  -v pingsaju-data:/data \
  -e CLIENT_ORIGIN=https://프론트-주소 \
  -e FORWARD_HEADERS=native \
  -e DISCORD_WEBHOOK_URL \
  pingsaju-server
```

## 공유 저장소 백업

하루에 한 번 실행한다. 서버를 끄지 않고 복사하고, 7일이 지난 백업은 지운다.

```bash
docker exec pingsaju backup-shares
```

백업은 `/data/backups`에 생긴다. 볼륨이 통째로 사라질 때를 대비해 배포 서비스의 볼륨 스냅샷을 켜거나 다른 곳으로 복사한다.

되돌릴 때는 아래 순서를 지킨다.

1. 서버를 멈춘다.
2. `/data/shares.db-journal`이 있으면 지운다. 서버가 저장 도중 꺼졌을 때 남는 파일이고, 그대로 두면 SQLite가 되돌린 DB에 적용해서 DB가 깨질 수 있다.
3. 백업 파일을 `/data/shares.db`로 복사한다.
4. 서버를 다시 켠다.

```bash
docker stop pingsaju
docker run --rm --volumes-from pingsaju --entrypoint sh pingsaju-server -c \
  'rm -f /data/shares.db-journal && cp /data/backups/shares-날짜.db /data/shares.db'
docker start pingsaju
```

## 배포한 뒤 확인

- [ ] `https://서버-주소/health`가 `{"status":"ok"}`를 준다
- [ ] 프론트 환경변수 `NEXT_PUBLIC_API_URL`에 서버 주소를 넣는다
- [ ] 배포된 프론트에서 풀이 만들기부터 공유까지 된다
- [ ] 다시 배포한 뒤에도 전에 만든 공유 링크가 열린다
