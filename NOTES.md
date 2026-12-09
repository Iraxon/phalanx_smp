# NOTES

A way to iterate over all entities on the server side.

```java
if (world instanceof ServerLevel l) {
    @SuppressWarnings("null")
    var list = l.getEntities(EntityTypeTest.forClass(Mob.class), PlayerLiegeUUID::isSet);
}
```
