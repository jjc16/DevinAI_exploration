import fs from 'fs';
import path from 'path';

const ROOT = path.resolve(__dirname, '..');
const DB_DEPENDENCY_PATTERN =
  /^(pg|pg-promise|mysql|mysql2|mssql|tedious|oracledb|sqlite3|better-sqlite3|mongodb|mongoose|knex|sequelize|typeorm|prisma|@prisma\/client|redis|ioredis|cassandra-driver|dynamoose|@aws-sdk\/client-dynamodb)$/;

const DB_CODE_PATTERN =
  /\b(SELECT\s+.+\s+FROM\s|INSERT\s+INTO\s|createConnection|createPool|new\s+Pool\(|mongoose|knex\(|PrismaClient)\b/i;

function collectSourceFiles(dir: string): string[] {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap((entry) => {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      return collectSourceFiles(full);
    }
    return entry.name.endsWith('.ts') ? [full] : [];
  });
}

describe('governance: no direct database access', () => {
  const pkg = JSON.parse(
    fs.readFileSync(path.join(ROOT, 'package.json'), 'utf8'),
  ) as { dependencies: Record<string, string>; devDependencies: Record<string, string> };

  it('declares no database driver or ORM dependencies', () => {
    const names = [
      ...Object.keys(pkg.dependencies ?? {}),
      ...Object.keys(pkg.devDependencies ?? {}),
    ];
    expect(names.filter((name) => DB_DEPENDENCY_PATTERN.test(name))).toEqual([]);
  });

  it('contains no database client code in src/', () => {
    const offenders = collectSourceFiles(path.join(ROOT, 'src')).filter((file) =>
      DB_CODE_PATTERN.test(fs.readFileSync(file, 'utf8')),
    );
    expect(offenders).toEqual([]);
  });
});
