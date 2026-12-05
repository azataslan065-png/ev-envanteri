# Ev Envanteri

Evdeki eşyaların kaydı: nerede durduğu, ne zaman alındığı, garantisi, bakımı ve kime ödünç verildiği.

- **Test sürümü:** `test/` — yalnızca Uygulama Merkezi'nden, test açıkken girilir (test erişim kapısı).
- **Kök sürüm:** yönetici onayından sonra `test/` buraya taşınır ve APK (`kanal=kok`) derlenir.
- Eşitleme: ev kodu → Firebase `envanter/<SHA-256(kod)>` (test: `envanter_test/…`).
