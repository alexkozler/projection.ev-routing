# Lcom/tcc/iap2server/Iap2SvcManager;->onCreate()V (from hyundai_kor_v040_261103)
# Ev.boot first; the body only uses other registers
.method public onCreate()V
.registers 4
invoke-static/range {p0 .. p0}, Lepp/ev/Ev;->boot(Landroid/content/Context;)V
invoke-super {p0}, Landroid/app/Application;->onCreate()V
const-string v0, "Iap2SvcManager"
const-string v1, "onCreate Iap2SvcManager"
invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
invoke-virtual {p0}, Landroid/content/ContextWrapper;->getApplicationContext()Landroid/content/Context;
move-result-object v0
new-instance v1, Landroid/content/Intent;
const-class v2, Lcom/tcc/iap2server/Iap2Service;
invoke-direct {v1, v0, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V
invoke-virtual {v0, v1}, Landroid/content/Context;->startService(Landroid/content/Intent;)Landroid/content/ComponentName;
return-void
.end method
