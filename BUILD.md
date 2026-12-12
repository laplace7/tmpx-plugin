# Update Version in `pom.xml` and `MANIFEST.MF`

```
mvn org.eclipse.tycho:tycho-versions-plugin:set-version -DnewVersion=1.0.x
```

# Building the `target/tmpx-plugin-VERSION.zip`

```
mvn clean package
```
