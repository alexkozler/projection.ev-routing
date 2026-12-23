# Lcom/tcc/iap2server/Iap2InitInformationMsg;->updateEaNativeScenario()V (from hyundai_kor_v040_261103)
# Ev.groups first; the body only uses other registers
.method public updateEaNativeScenario()V
.registers 3
invoke-static {}, Lepp/ev/Ev;->groups()V
const-string v0, "persist.iap2.ean.scenario"
invoke-static {v0}, Landroid/os/SystemProperties;->get(Ljava/lang/String;)Ljava/lang/String;
move-result-object v0
const-string v1, "1"
invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v1
if-eqz v1, :cond_12
const/4 v0, 0x1
sput v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mEaNativeScenario:I
:goto_11
return-void
:cond_12
const-string v1, "2"
invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
move-result v0
if-eqz v0, :cond_1e
const/4 v0, 0x2
sput v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mEaNativeScenario:I
goto :goto_11
:cond_1e
const/4 v0, 0x0
sput v0, Lcom/tcc/iap2server/Iap2InitInformationMsg;->mEaNativeScenario:I
goto :goto_11
.end method
