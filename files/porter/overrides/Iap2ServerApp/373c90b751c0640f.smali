# Lcom/tcc/iap2server/Iap2HandleNoti;->sendEventToNotiHandler(IIILjava/lang/Object;)V (from hyundai_kor_v040_261103)
# Ev.noti first; the body only uses other registers
.method public sendEventToNotiHandler(IIILjava/lang/Object;)V
.registers 9
invoke-static/range {p1 .. p4}, Lepp/ev/Ev;->noti(IIILjava/lang/Object;)V
new-instance v0, Landroid/os/Message;
invoke-direct {v0}, Landroid/os/Message;-><init>()V
iput p1, v0, Landroid/os/Message;->what:I
iput p2, v0, Landroid/os/Message;->arg1:I
iput p3, v0, Landroid/os/Message;->arg2:I
iput-object p4, v0, Landroid/os/Message;->obj:Ljava/lang/Object;
iget-object v1, v0, Landroid/os/Message;->obj:Ljava/lang/Object;
invoke-virtual {p0, p1, p2, p3, v1}, Lcom/tcc/iap2server/Iap2HandleNoti;->checkListenerType(IIILjava/lang/Object;)I
move-result v1
new-instance v2, Lcom/tcc/iap2schema/MSG_NOTI;
invoke-direct {v2, v1, v0}, Lcom/tcc/iap2schema/MSG_NOTI;-><init>(ILandroid/os/Message;)V
sget-boolean v0, Lcom/tcc/iap2server/Iap2HandleNoti;->debug:Z
if-eqz v0, :cond_3a
const-string v0, "Iap2Service"
new-instance v1, Ljava/lang/StringBuilder;
invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V
const-string v3, "add notiEvent to noti Q(what "
invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;
move-result-object v1
const-string v3, ")"
invoke-virtual {v1, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;
move-result-object v1
invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;
move-result-object v1
invoke-static {v0, v1}, Landroid/util/Log;->d(Ljava/lang/String;Ljava/lang/String;)I
:cond_3a
iget-object v0, p0, Lcom/tcc/iap2server/Iap2HandleNoti;->mNotifyQueue:Ljava/util/concurrent/BlockingQueue;
invoke-interface {v0, v2}, Ljava/util/concurrent/BlockingQueue;->offer(Ljava/lang/Object;)Z
return-void
.end method
